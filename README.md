# Employee CRUD (ESD project 4.2)

React (Vite) + Spring Boot 3 + PostgreSQL, Google OAuth 2.0 with Admin / Normal User roles.

```
employee-crud/
├── backend/     Spring Boot API (Java 21, Maven)
├── frontend/    React app (Vite)
├── database/    create_tables.sql, alter_tables.sql, insert_data.sql, drop_tables.sql, run_scripts.sh
└── docker-compose.yml   optional PostgreSQL
```

The separate PDF `ESD_Database_Design.pdf` is deliverable 2 (class diagram, OR mapping, scripts).

## Deliverables map

| Deliverable | Where |
|---|---|
| 1a Web front end | `frontend/` |
| 1b Backend as designed in class | `backend/`: controller → service → repository → entity |
| 1c Google OAuth with RBAC | `SecurityConfig`, `RoleResolver`, `EmployeeController` (`@PreAuthorize`), `App.jsx` |
| 1d Separate Admin and User emails | see "Roles" below |
| 1e/1f Validation, no 500 for expected errors | `EmployeeRequest`, `ApiException`, `GlobalExceptionHandler`, form validation in `EmployeeForm.jsx` |
| 2 Database design PDF | `ESD_Database_Design.pdf`, scripts in `database/` |
| 3 Demo | "Demo script" below |

## Requirements

| Requirement | Implementation |
|---|---|
| Employee details at registration | first name, last name (optional), email, title, department, photograph (`EmployeeForm.jsx`, validated again by `EmployeeRequest`) |
| Photograph not saved as BLOB | `PhotoStorageService` writes `backend/uploads/<uuid>.jpg`; `employees.photograph_path` stores only the file name. MIME type and magic bytes are checked; max 2 MB |
| Department drop-down | `GET /api/departments` returns capacity and headcount; full departments are disabled in the `<select>` |
| Department capacity check | `EmployeeService.reserveSeatIn()` locks the department row (`SELECT … FOR UPDATE`), counts employees, and returns HTTP 409 when full. Checked on registration and when an employee changes department |
| Unique employee ID | Assigned as `EMP00001`… from sequence `employee_id_seq`; `employee_id` is the primary key |
| Edit everything incl. ID, photograph, department | `PUT /api/employees/{employeeId}`. The ID is changed with a native `UPDATE` (JPA cannot change a managed `@Id`); the old photo file is deleted only after the transaction commits |

## Database

The schema is the **Departments** and **Employees** tables of the Academic-ERP class diagram, with identical column and key names (`department_id`, `employee_id`, `photograph_path`, FK column `department`, …). Nothing else is added.

```
departments (department_id PK, name, capacity)
employees   (employee_id PK, first_name, last_name, email UNIQUE NOT NULL, title, photograph_path, department FK)
```

Hibernate runs with `ddl-auto: validate`: the SQL scripts own the schema.

## Roles (Google OAuth + RBAC)

| Role | Who | Can do |
|---|---|---|
| **ADMIN** | Google accounts listed in `ADMIN_EMAILS` | view, register, edit, delete employees |
| **USER** (Normal User) | any Google account whose email matches an `employees.email` | view the staff directory and department seats (read-only) |
| refused | every other Google account | login fails with an explanation |

No users or roles table is added, so the schema stays a subset of the ERP design. **Use two different Gmail accounts**: one in `ADMIN_EMAILS`, another registered as an employee by the admin.

Enforcement is in three places: URL rules in `SecurityConfig`, `@PreAuthorize("hasRole('ADMIN')")` on the write endpoints, and the UI hides what a Normal User cannot use. Anything blocked comes back as JSON (`401` not signed in, `403` wrong role).

## 1. Prerequisites (WSL / Ubuntu)

```bash
sudo apt update
sudo apt install -y openjdk-21-jdk maven postgresql
# Node.js 20 or newer for the frontend (for example via nvm)
```

## 2. Database

WSL has no systemd, so use `service`:

```bash
sudo service postgresql start
sudo -u postgres psql -c "CREATE USER esd WITH PASSWORD 'esd';"
sudo -u postgres psql -c "CREATE DATABASE employee_db OWNER esd;"

cd database
./run_scripts.sh            # create_tables.sql -> alter_tables.sql -> insert_data.sql
./run_scripts.sh --reset    # drop everything first (development only)
```

Docker alternative: `docker compose up -d`, then `./run_scripts.sh`.

## 3. Google OAuth client

1. Google Cloud Console → create a project.
2. Configure the consent screen (Google Auth Platform): user type **External**; under **Test users** add **both** Gmail accounts (the admin and the normal user).
3. Create credentials → **OAuth client ID** → **Web application**
   - Authorized JavaScript origin: `http://localhost:5173`
   - Authorized redirect URI: `http://localhost:5173/login/oauth2/code/google`
4. Copy the client ID and secret.

The redirect URI uses port **5173** because the browser always talks to the Vite dev server, which forwards `/api`, `/oauth2` and `/login/oauth2` to Spring Boot. One origin means the session cookie just works and no CORS is needed.

## 4. Run

```bash
# backend
cd backend
cp .env.example .env         # client ID, secret, ADMIN_EMAILS
set -a; source .env; set +a
mvn spring-boot:run          # http://localhost:8080

# frontend (second terminal)
cd frontend
npm install
npm run dev                  # open http://localhost:5173
```

## REST API

| Method | Path | Role | Notes |
|---|---|---|---|
| GET | `/api/me` | any | name, email, picture, role |
| GET | `/api/departments` | any | `[{departmentId, name, capacity, employeeCount, seatsLeft}]` |
| GET | `/api/employees?q=` | any | list, optional search |
| GET | `/api/employees/{employeeId}` | any | one employee |
| GET | `/api/photos/{file}` | any | stored photograph |
| POST | `/api/employees` | ADMIN | multipart: `data` (JSON) + `photo` (required). `201`; `409` if department full |
| PUT | `/api/employees/{employeeId}` | ADMIN | multipart: `data` (JSON incl. `employeeId`) + `photo` (optional) |
| DELETE | `/api/employees/{employeeId}` | ADMIN | `204`, deletes the photograph file too |
| POST | `/api/logout` | any | `204` |

Errors use RFC 7807 problem details: `{ status, detail, fieldErrors? }`.

| Situation | Status |
|---|---|
| Validation failure, bad JSON, wrong type, missing part, bad photograph | 400 |
| Not signed in | 401 |
| Normal User calls an admin endpoint, or CSRF token missing | 403 |
| Unknown employee or URL | 404 |
| Department full, duplicate employee ID, duplicate email | 409 |
| Photograph over 2 MB | 413 |
| Wrong HTTP method / content type | 405 / 415 |
| Genuine bug (logged) | 500 |

## Demo script

**A. Normal flow (admin)**
1. Sign in with the admin Gmail → header shows **Admin**.
2. Register an employee in **Engineering** using the second Gmail as the email → `EMP00001` is assigned. Show the file in `backend/uploads/` and the row: `SELECT employee_id, photograph_path, department FROM employees;`
3. Register two employees in **Legal** → Legal shows **Full** and is disabled in the drop-down.
4. Edit an employee: change the employee ID to `EMP-LEAD-01`, replace the photograph, move to Engineering → the old file is gone, seat counts update.
5. Delete an employee → the row and photograph file are removed.

**B. Exception flow**
1. Submit the form empty → field messages; no photograph → "Add a photograph".
2. Choose a `.pdf` or a photograph over 2 MB → rejected in the UI. Rename a text file to `.jpg` and upload it with the API → 400 (magic-byte check).
3. Register a third employee into Legal (or move someone there) → 409 "Legal is full".
4. Reuse an existing email → 409 on the email field. Change an ID to an existing ID → 409 on the ID field.
5. Open `http://localhost:5173/employees/ZZZ/edit` → "No employee with ID ZZZ." (404, no crash).
6. Browser console, signed in: `fetch('/api/employees', {method:'POST'}).then(r => r.json()).then(console.log)` → 403 (CSRF) and not a 500.

**C. OAuth and RBAC**
1. Sign out, sign in with the **employee** Gmail → header shows **Employee**; no Register/Edit/Delete; `/employees/new` redirects to the list with a message.
2. Browser console as that user:
   ```js
   fetch('/api/employees/EMP00001', { method: 'DELETE',
     headers: { 'X-XSRF-TOKEN': document.cookie.match(/XSRF-TOKEN=([^;]+)/)[1] } })
     .then(r => r.json()).then(console.log)
   ```
   → `403 "Only an admin can do this."`
3. Sign in with a third Google account that is not registered → login is refused with an explanation.

## Where to change what

| To change… | Edit |
|---|---|
| Add a field to an employee (e.g. phone) | `database/create_tables.sql` (+ a new `alter_` script on an existing DB) → `Employee.java` → `EmployeeRequest.java` → `EmployeeResponse.java` → `EmployeeService.copyDetails()` → `EmployeeForm.jsx` / `EmployeeList.jsx` → update the PDF |
| Departments or capacities | `database/insert_data.sql` (or `UPDATE departments …`); the rule itself is `EmployeeService.reserveSeatIn()` |
| Employee ID format | `EmployeeService.nextEmployeeId()`, pattern in `EmployeeRequest`, sequence in `create_tables.sql` |
| Photograph rules (size, types) | `PhotoStorageService`, `spring.servlet.multipart` in `application.yml`, constants in `EmployeeForm.jsx` |
| Who is Admin / User | `ADMIN_EMAILS`; logic in `RoleResolver` |
| What each role may do | `SecurityConfig` URL rules, `@PreAuthorize` in `EmployeeController`, `isAdmin` in `App.jsx` / `EmployeeList.jsx` |
| Another OAuth provider | `spring.security.oauth2.client.registration` in `application.yml`, the link in `SignIn.jsx` |
| Error messages and status codes | `ApiException` + `GlobalExceptionHandler`; display in `api.js` (`messageOf`) |
| Validation rules | `EmployeeRequest` annotations (server), `EmployeeForm.jsx` (client) |
| Database name or credentials | `.env` / `application.yml` |

## Design decisions worth explaining

- **`employee_id` is the primary key** (as in the ERP diagram) and still editable; foreign keys that point at it in the wider ERP would use `ON UPDATE CASCADE`.
- **Pessimistic lock for capacity.** "Count then insert" has a race; locking one Departments row serialises writers for that department only.
- **Files follow the transaction.** `afterCompletion` deletes the old photograph only after commit and the new upload on rollback, so disk and database never disagree.
- **Backend-for-frontend OAuth.** Tokens stay in the Spring session instead of `localStorage`, which protects them from XSS; CSRF tokens protect the cookie session.
- **Schema owned by SQL.** Hibernate validates only, so the scripts are the single source of truth.

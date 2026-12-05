package edu.iiitb.esd.employee.employee;

import edu.iiitb.esd.employee.common.ApiException;
import edu.iiitb.esd.employee.department.Department;
import edu.iiitb.esd.employee.department.DepartmentRepository;
import edu.iiitb.esd.employee.storage.PhotoStorageService;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class EmployeeService {

    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final PhotoStorageService photos;
    private final JdbcTemplate jdbc;
    private final EntityManager entityManager;

    public EmployeeService(EmployeeRepository employees, DepartmentRepository departments,
                           PhotoStorageService photos, JdbcTemplate jdbc, EntityManager entityManager) {
        this.employees = employees;
        this.departments = departments;
        this.photos = photos;
        this.jdbc = jdbc;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> list(String query) {
        List<Employee> found = (query == null || query.isBlank())
                ? employees.findAllByOrderByEmployeeIdAsc()
                : employees.search("%" + query.trim().toLowerCase(Locale.ROOT) + "%");
        return found.stream().map(EmployeeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public EmployeeResponse get(String employeeId) {
        return EmployeeResponse.from(find(employeeId));
    }

    /** Registration: checks capacity, stores the photograph on disk, assigns a unique employee ID. */
    @Transactional
    public EmployeeResponse register(EmployeeRequest req, MultipartFile photo) {
        String email = normalizeEmail(req.email());
        if (employees.existsByEmailIgnoreCase(email)) {
            throw duplicateEmail();
        }
        Department department = reserveSeatIn(req.departmentId());

        String photographPath = photos.store(photo);
        // If anything below fails, the transaction rolls back and the orphaned file is removed.
        afterTransaction(null, () -> photos.deleteQuietly(photographPath));

        Employee e = new Employee();
        e.setEmployeeId(nextEmployeeId());
        e.setPhotographPath(photographPath);
        copyDetails(req, email, department, e);
        entityManager.persist(e);
        entityManager.flush();
        return EmployeeResponse.from(e);
    }

    /** Update: every field may change, including employee ID, photograph and department. */
    @Transactional
    public EmployeeResponse update(String employeeId, EmployeeRequest req, MultipartFile photo) {
        Employee e = find(employeeId);
        String currentId = e.getEmployeeId();

        if (req.employeeId() == null || req.employeeId().isBlank()) {
            throw ApiException.badRequest("employeeId", "Enter an employee ID.");
        }
        String newId = req.employeeId().trim().toUpperCase(Locale.ROOT);
        if (!newId.equals(currentId) && employees.existsById(newId)) {
            throw ApiException.conflict("employeeId", newId + " already belongs to another employee.");
        }

        String email = normalizeEmail(req.email());
        if (employees.existsByEmailIgnoreCaseAndEmployeeIdNot(email, currentId)) {
            throw duplicateEmail();
        }

        // Capacity is checked only when the employee moves into a different department.
        Department department = e.getDepartment();
        if (!department.getDepartmentId().equals(req.departmentId())) {
            department = reserveSeatIn(req.departmentId());
        }

        if (photo != null && !photo.isEmpty()) {
            String oldPath = e.getPhotographPath();
            String newPath = photos.store(photo);
            e.setPhotographPath(newPath);
            // Commit -> old photo is no longer needed. Rollback -> discard the new upload.
            afterTransaction(() -> photos.deleteQuietly(oldPath), () -> photos.deleteQuietly(newPath));
        }

        copyDetails(req, email, department, e);

        if (newId.equals(currentId)) {
            employees.flush();
        } else {
            employees.changeEmployeeId(currentId, newId); // flushes the other changes first
        }
        return EmployeeResponse.from(find(newId));
    }

    @Transactional
    public void delete(String employeeId) {
        Employee e = find(employeeId);
        String photographPath = e.getPhotographPath();
        employees.delete(e);
        afterTransaction(() -> photos.deleteQuietly(photographPath), null);
    }

    // ---------------------------------------------------------------- helpers

    private Employee find(String employeeId) {
        return employees.findById(employeeId)
                .orElseThrow(() -> ApiException.notFound("No employee with ID " + employeeId + "."));
    }

    /**
     * Locks the department row, then counts its employees. Because of the row lock, two
     * concurrent registrations into the last free seat can't both succeed.
     */
    private Department reserveSeatIn(Integer departmentId) {
        Department d = departments.findByIdForUpdate(departmentId)
                .orElseThrow(() -> ApiException.badRequest("departmentId", "Choose a department from the list."));
        long headcount = employees.countInDepartment(d.getDepartmentId());
        if (headcount >= d.getCapacity()) {
            throw ApiException.conflict("departmentId",
                    d.getName() + " is full (" + d.getCapacity() + " of " + d.getCapacity()
                            + " seats taken). Choose another department.");
        }
        return d;
    }

    /**
     * EMP + 5-digit number from the employee_id_seq sequence. Because IDs are editable, an
     * admin may already have used the next value, so any taken number is skipped.
     */
    private String nextEmployeeId() {
        String candidate;
        do {
            Long n = jdbc.queryForObject("SELECT nextval('employee_id_seq')", Long.class);
            candidate = String.format("EMP%05d", n);
        } while (employees.existsById(candidate));
        return candidate;
    }

    private static void copyDetails(EmployeeRequest req, String email, Department department, Employee e) {
        e.setFirstName(req.firstName().trim());
        e.setLastName(req.lastName() == null || req.lastName().isBlank() ? null : req.lastName().trim());
        e.setEmail(email);
        e.setTitle(req.title().trim());
        e.setDepartment(department);
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static ApiException duplicateEmail() {
        return ApiException.conflict("email", "Another employee already uses this email address.");
    }

    /** Keeps photograph files on disk consistent with the database outcome. */
    private static void afterTransaction(Runnable onCommit, Runnable onRollback) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                Runnable action = (status == STATUS_COMMITTED) ? onCommit : onRollback;
                if (action != null) {
                    action.run();
                }
            }
        });
    }
}

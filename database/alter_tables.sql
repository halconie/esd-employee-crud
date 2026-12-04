-- =====================================================================
-- alter_tables.sql
-- Adds foreign keys and supporting indexes after all tables exist.
-- =====================================================================

-- Employees.department -> Departments.department_id
-- ON UPDATE CASCADE : a renumbered department follows through to its employees
-- ON DELETE RESTRICT: a department that still has employees cannot be deleted
ALTER TABLE employees
    ADD CONSTRAINT fk_employees_department
        FOREIGN KEY (department)
        REFERENCES departments (department_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT;

-- PostgreSQL does not index foreign keys automatically. The capacity check
-- counts employees per department on every registration, so index it.
CREATE INDEX IF NOT EXISTS idx_employees_department ON employees (department);

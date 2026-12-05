package edu.iiitb.esd.employee.employee;

import edu.iiitb.esd.employee.department.Department;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Maps table Employees
 * (employee_id, first_name, last_name, email, title, photograph_path, department).
 */
@Entity
@Table(name = "employees")
public class Employee {

    /** Primary key, assigned by the application (EMP00001 ...) and editable by an admin. */
    @Id
    @Column(name = "employee_id", length = 20)
    private String employeeId;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "last_name", length = 50)
    private String lastName;

    @Column(name = "email", nullable = false, unique = true, length = 100)
    private String email;

    @Column(name = "title", nullable = false, length = 100)
    private String title;

    /** File name under app.upload-dir. The image itself is NOT stored in the database. */
    @Column(name = "photograph_path", nullable = false, length = 255)
    private String photographPath;

    /** FK column "department" -> departments.department_id (many employees, one department). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department", nullable = false)
    private Department department;

    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getPhotographPath() { return photographPath; }
    public void setPhotographPath(String photographPath) { this.photographPath = photographPath; }

    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
}

package edu.iiitb.esd.employee.department;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Maps table Departments (department_id, name, capacity). */
@Entity
@Table(name = "departments")
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "department_id")
    private Integer departmentId;

    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    /** Maximum number of employees this department can hold. */
    @Column(name = "capacity", nullable = false)
    private Integer capacity;

    protected Department() { }

    public Integer getDepartmentId() { return departmentId; }
    public String getName() { return name; }
    public Integer getCapacity() { return capacity; }
}

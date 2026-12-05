package edu.iiitb.esd.employee.department;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only: departments are master data loaded by database/insert_data.sql. */
@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentRepository departments;

    public DepartmentController(DepartmentRepository departments) {
        this.departments = departments;
    }

    @GetMapping
    public List<DepartmentView> list() {
        return departments.findAllWithHeadcount();
    }
}

package edu.iiitb.esd.employee.employee;

public record EmployeeResponse(
        String employeeId,
        String firstName,
        String lastName,
        String email,
        String title,
        Integer departmentId,
        String departmentName,
        String photographUrl) {

    static EmployeeResponse from(Employee e) {
        return new EmployeeResponse(
                e.getEmployeeId(),
                e.getFirstName(),
                e.getLastName(),
                e.getEmail(),
                e.getTitle(),
                e.getDepartment().getDepartmentId(),
                e.getDepartment().getName(),
                "/api/photos/" + e.getPhotographPath());
    }
}

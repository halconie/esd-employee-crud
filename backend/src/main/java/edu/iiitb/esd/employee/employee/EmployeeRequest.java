package edu.iiitb.esd.employee.employee;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * JSON part ("data") of the multipart request. employeeId is ignored on registration
 * (the system assigns one) and required on update (so it can be changed).
 */
public record EmployeeRequest(
        @Pattern(regexp = "^[A-Za-z0-9-]{3,20}$", message = "Use 3 to 20 letters, digits or hyphens.")
        String employeeId,

        @NotBlank(message = "Enter a first name.")
        @Size(max = 50, message = "First name can be at most 50 characters.")
        String firstName,

        @Size(max = 50, message = "Last name can be at most 50 characters.")
        String lastName,

        @NotBlank(message = "Enter an email address.")
        @Email(message = "Enter a valid email address.")
        @Size(max = 100, message = "Email can be at most 100 characters.")
        String email,

        @NotBlank(message = "Enter a title.")
        @Size(max = 100, message = "Title can be at most 100 characters.")
        String title,

        @NotNull(message = "Choose a department.")
        Integer departmentId
) { }

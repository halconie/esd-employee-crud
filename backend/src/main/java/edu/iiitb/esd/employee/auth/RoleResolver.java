package edu.iiitb.esd.employee.auth;

import edu.iiitb.esd.employee.config.AppProperties;
import edu.iiitb.esd.employee.employee.EmployeeRepository;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Decides the role of a Google account at login:
 *   ADMIN - the email is listed in app.admin-emails (ADMIN_EMAILS)
 *   USER  - the email belongs to a registered employee (Employees.email)
 *   none  - login is refused
 * No extra table is needed, so the schema stays a subset of the Academic-ERP design.
 */
@Component
public class RoleResolver {

    private final AppProperties props;
    private final EmployeeRepository employees;

    public RoleResolver(AppProperties props, EmployeeRepository employees) {
        this.props = props;
        this.employees = employees;
    }

    public Optional<String> roleFor(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (props.adminEmails().contains(normalized)) {
            return Optional.of(Roles.ADMIN);
        }
        if (employees.existsByEmailIgnoreCase(normalized)) {
            return Optional.of(Roles.USER);
        }
        return Optional.empty();
    }
}

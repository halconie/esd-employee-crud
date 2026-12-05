package edu.iiitb.esd.employee.config;

import java.util.List;
import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds the "app.*" section of application.yml. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(String uploadDir, String frontendUrl, List<String> adminEmails) {

    public AppProperties {
        adminEmails = adminEmails == null ? List.of() : adminEmails.stream()
                .map(email -> email.trim().toLowerCase(Locale.ROOT))
                .filter(email -> !email.isEmpty())
                .toList();
    }
}

package edu.iiitb.esd.employee.auth;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lets the React app ask "who is signed in, and with which role?". 401 means nobody. */
@RestController
public class MeController {

    @GetMapping("/api/me")
    public Map<String, Object> me(Authentication authentication) {
        OAuth2User user = (OAuth2User) authentication.getPrincipal();
        String role = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .findFirst()
                .orElse(Roles.USER);

        Map<String, Object> me = new LinkedHashMap<>();
        me.put("name", user.getAttribute("name"));
        me.put("email", user.getAttribute("email"));
        me.put("picture", user.getAttribute("picture"));
        me.put("role", role);
        return me;
    }
}

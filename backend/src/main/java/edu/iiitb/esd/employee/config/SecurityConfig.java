package edu.iiitb.esd.employee.config;

import edu.iiitb.esd.employee.auth.RoleResolver;
import edu.iiitb.esd.employee.auth.Roles;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;

/**
 * Google OAuth 2.0 / OpenID Connect login with role-based access control.
 *
 * Spring Boot is the OAuth client ("backend for frontend"): it keeps Google's tokens
 * server-side and gives the browser an HttpOnly session cookie.
 *
 * Access rules
 *   GET    /api/**              ADMIN or USER  (view employees, departments, photos)
 *   POST/PUT/DELETE employees   ADMIN only     (also enforced by @PreAuthorize in the controller)
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, AppProperties props, RoleResolver roles) throws Exception {
        String frontend = props.frontendUrl();

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/oauth2/**", "/login/**", "/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole(Roles.ADMIN, Roles.USER)
                .requestMatchers("/api/employees", "/api/employees/**").hasRole(Roles.ADMIN)
                .anyRequest().authenticated())

            .oauth2Login(oauth -> oauth
                .userInfoEndpoint(info -> info.oidcUserService(roleAwareOidcUserService(roles)))
                .successHandler(new SimpleUrlAuthenticationSuccessHandler(frontend + "/"))
                .failureHandler((request, response, ex) ->
                        response.sendRedirect(frontend + "/?loginError=" + loginErrorCode(ex))))

            // JSON errors instead of redirects or HTML pages
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, e) ->
                        writeProblem(response, HttpStatus.UNAUTHORIZED, "Sign in to continue."))
                .accessDeniedHandler((request, response, e) ->
                        writeProblem(response, HttpStatus.FORBIDDEN, e instanceof CsrfException
                                ? "Your security token is missing or expired. Reload the page and try again."
                                : "Only an admin can do this.")))

            .logout(logout -> logout
                .logoutUrl("/api/logout")
                .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))

            // CSRF for a cookie-based SPA: XSRF-TOKEN cookie -> X-XSRF-TOKEN header
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler()));

        return http.build();
    }

    /** Loads the Google user, then attaches ROLE_ADMIN or ROLE_USER, or refuses the login. */
    private static OAuth2UserService<OidcUserRequest, OidcUser> roleAwareOidcUserService(RoleResolver roles) {
        OidcUserService google = new OidcUserService();
        return request -> {
            OidcUser user = google.loadUser(request);
            if (!Boolean.TRUE.equals(user.getEmailVerified())) {
                throw loginDenied("email_not_verified", "The Google account email is not verified.");
            }
            String role = roles.roleFor(user.getEmail())
                    .orElseThrow(() -> loginDenied("not_registered",
                            "This Google account is neither an admin nor a registered employee."));
            return new DefaultOidcUser(
                    List.of(new SimpleGrantedAuthority("ROLE_" + role)),
                    user.getIdToken(), user.getUserInfo(), "email");
        };
    }

    private static OAuth2AuthenticationException loginDenied(String code, String message) {
        return new OAuth2AuthenticationException(new OAuth2Error(code, message, null), message);
    }

    private static String loginErrorCode(Exception ex) {
        String code = (ex instanceof OAuth2AuthenticationException oauth)
                ? oauth.getError().getErrorCode()
                : "failed";
        return URLEncoder.encode(code, StandardCharsets.UTF_8);
    }

    private static void writeProblem(HttpServletResponse response, HttpStatus status, String detail) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"status\":" + status.value()
                + ",\"title\":\"" + status.getReasonPhrase()
                + "\",\"detail\":\"" + detail + "\"}");
    }
}

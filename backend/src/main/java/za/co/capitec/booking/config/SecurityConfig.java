package za.co.capitec.booking.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Who may call what.
 * <ul>
 *   <li>{@code /api/admin/**} (managing branches, seeing bookings) needs the staff account, sent with
 *       HTTP Basic on every request. The account comes from {@code spring.security.user.*} in application.yml,
 *       which reads the ADMIN_USERNAME / ADMIN_PASSWORD environment variables.</li>
 *   <li>Everything else (the customer API, the React app, Swagger, health checks) stays public.</li>
 * </ul>
 * In a real bank this would be the bank's identity provider (OAuth2 / OpenID Connect) instead of one shared
 * account, but the rule "admin URLs need the ADMIN role" would stay the same.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().permitAll())
                .httpBasic(basic -> basic.authenticationEntryPoint(jsonUnauthorized()))
                // Stateless: no login session or cookie. The credentials travel in the Authorization header,
                // which the browser never adds on its own, so cross-site request forgery (CSRF) is not possible
                // and CSRF tokens are not needed.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable());
        return http.build();
    }

    /**
     * Answers a missing or wrong login with the same problem-details JSON as every other API error.
     * It deliberately leaves out the {@code WWW-Authenticate} header: with it, the browser would show its own
     * login pop-up on top of the admin page's sign-in form.
     */
    private static AuthenticationEntryPoint jsonUnauthorized() {
        return (request, response, exception) -> {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType("application/problem+json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("""
                    {"status":401,"title":"Unauthorized","detail":"Please sign in with the staff account."}""");
        };
    }
}

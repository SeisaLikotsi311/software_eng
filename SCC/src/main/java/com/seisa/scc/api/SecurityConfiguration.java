package com.seisa.scc.api;

import com.seisa.scc.auth.Account;
import com.seisa.scc.auth.AccountSettings;
import com.seisa.scc.auth.LoginService;
import com.seisa.scc.auth.PasswordHasher;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

import java.io.IOException;

/**
 * Requires a login for the whole API.
 *
 * <p>After a login, the browser holds a session cookie that page scripts cannot read.
 * Because browsers send cookies automatically, another website could try to send requests
 * in the user's name. To stop that, every request that changes something must also carry a
 * token that only our own page can read (CSRF protection).
 */
@Configuration
class SecurityConfiguration {
    /** Loads the account from the settings. Tests replace it. */
    @Bean
    Account account() {
        return AccountSettings.load()
                .orElseThrow(() -> new IllegalStateException(AccountSettings.MISSING_MESSAGE));
    }

    /** Connects Spring Security to the login that the terminal also uses. */
    @Bean
    AuthenticationProvider authenticationProvider(Account account) {
        return new LoginServiceAdapter(new LoginService(account, new PasswordHasher()));
    }

    /**
     * Sets the rules for every request. Spring handles {@code POST /api/login} and
     * {@code POST /api/logout} itself. Failures are answered with the same JSON shape as
     * other errors, not with a redirect to a login page.
     */
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests.anyRequest().authenticated())
                .csrf(csrf -> csrf.spa())
                .formLogin(login -> login
                        .loginProcessingUrl("/api/login")
                        .successHandler((request, response, user) ->
                                response.setStatus(HttpStatus.NO_CONTENT.value()))
                        .failureHandler((request, response, error) ->
                                write(response, HttpStatus.UNAUTHORIZED,
                                        "Wrong username or password")))
                .logout(logout -> logout
                        .logoutUrl("/api/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(
                                HttpStatus.NO_CONTENT)))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, error) ->
                                write(response, HttpStatus.UNAUTHORIZED, "Log in first"))
                        .accessDeniedHandler((request, response, error) ->
                                write(response, HttpStatus.FORBIDDEN,
                                        "The request could not be verified. "
                                                + "Reload the page and try again.")))
                .build();
    }

    /**
     * Writes an error in the shape the rest of the API uses. Only fixed messages are
     * passed in, so nothing needs escaping.
     */
    private static void write(HttpServletResponse response, HttpStatus status, String detail)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getWriter().write(
                "{\"status\":" + status.value() + ",\"detail\":\"" + detail + "\"}");
    }
}

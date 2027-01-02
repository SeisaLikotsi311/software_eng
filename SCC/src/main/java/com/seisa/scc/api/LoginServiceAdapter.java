package com.seisa.scc.api;

import com.seisa.scc.auth.LoginService;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;

/**
 * Lets Spring Security use the app's own {@link LoginService}.
 *
 * <p>This is the Adapter pattern. Spring Security expects an
 * {@code AuthenticationProvider}; the app has a plain Java class that knows nothing about
 * Spring. The adapter translates between them, so neither has to change and the terminal
 * keeps using the same login.
 */
final class LoginServiceAdapter implements AuthenticationProvider {
    private final LoginService logins;

    /**
     * @param logins decides whether a login is right
     */
    LoginServiceAdapter(LoginService logins) {
        this.logins = logins;
    }

    /**
     * Translates Spring's request into a call to {@link LoginService}, and the answer
     * into what Spring expects. The password is left out of the result.
     *
     * @throws BadCredentialsException when the username or password is wrong
     */
    @Override
    public Authentication authenticate(Authentication request) {
        String username = request.getName();
        char[] password = String.valueOf(request.getCredentials()).toCharArray();
        if (!logins.isValid(username, password)) {
            throw new BadCredentialsException("Wrong username or password");
        }
        return UsernamePasswordAuthenticationToken.authenticated(username, null, List.of());
    }

    /** Tells Spring that this adapter handles logins with a username and password. */
    @Override
    public boolean supports(Class<?> type) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(type);
    }
}

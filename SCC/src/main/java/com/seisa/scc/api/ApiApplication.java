package com.seisa.scc.api;

import com.seisa.scc.auth.AccountSettings;
import com.seisa.scc.config.DatabaseSettings;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Starts the REST API that the React app will call.
 *
 * <p>This is the second way into the app. {@code SccApplication} starts the
 * terminal version, and both use the same {@code PayoutService}. Spring only looks
 * for its classes in this package, so the commission rules stay free of Spring.
 */
@SpringBootApplication
public class ApiApplication {
    /** Starts the web server, if the database and the login are configured. */
    public static void main(String[] args) {
        if (!DatabaseSettings.isConfigured()) {
            System.out.println("Set " + DatabaseSettings.ENV_URL + " to start the API.");
            return;
        }
        if (AccountSettings.load().isEmpty()) {
            System.out.println(AccountSettings.MISSING_MESSAGE);
            return;
        }
        SpringApplication.run(ApiApplication.class, args);
    }
}

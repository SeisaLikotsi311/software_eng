package com.seisa.scc.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

/** Tells the frontend who is logged in. */
@RestController
class SessionController {
    /**
     * The JSON body of {@code GET /api/session}.
     *
     * @param username who is logged in
     */
    record Session(String username) {
    }

    /**
     * Handles {@code GET /api/session}. Without a login the request never gets here,
     * because {@link SecurityConfiguration} answers it with 401 Unauthorized.
     */
    @GetMapping("/api/session")
    Session current(Principal user) {
        return new Session(user.getName());
    }
}

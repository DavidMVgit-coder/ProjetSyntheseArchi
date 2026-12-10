package api.auth;

import api.lobby.AuthenticationRequiredException;
import jakarta.ws.rs.core.SecurityContext;

import java.security.Principal;
import java.util.UUID;


public final class AuthenticatedPlayer {

    private static final String MESSAGE = "Un joueur authentifié est requis.";

    private AuthenticatedPlayer() {
    }


    public static UUID required(SecurityContext securityContext) {
        Principal principal = securityContext == null ? null : securityContext.getUserPrincipal();
        if (principal == null || principal.getName() == null) {
            throw new AuthenticationRequiredException(MESSAGE);
        }

        String name = principal.getName();
        try {
            UUID playerId = UUID.fromString(name);
            if (!playerId.toString().equalsIgnoreCase(name)) {
                throw new AuthenticationRequiredException(MESSAGE);
            }
            return playerId;
        } catch (IllegalArgumentException exception) {
            throw new AuthenticationRequiredException(MESSAGE);
        }
    }
}

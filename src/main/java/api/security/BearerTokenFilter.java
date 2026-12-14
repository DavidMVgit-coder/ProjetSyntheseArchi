package api.security;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.SecurityContext;
import player.application.port.TokenService;

import java.security.Principal;
import java.util.Objects;
import java.util.UUID;

@Priority(Priorities.AUTHENTICATION)
public class BearerTokenFilter implements ContainerRequestFilter {

    private static final String BEARER = "Bearer ";

    private final TokenService tokenService;

    public BearerTokenFilter(TokenService tokenService) {
        this.tokenService = Objects.requireNonNull(tokenService);
    }

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String authorization = requestContext.getHeaderString("Authorization");
        if (authorization == null || !authorization.startsWith(BEARER)) {
            return;
        }
        tokenService.verify(authorization.substring(BEARER.length()).strip())
                .ifPresent(playerId -> requestContext.setSecurityContext(
                        new PlayerSecurityContext(playerId, requestContext.getSecurityContext().isSecure())));
    }

    private record PlayerSecurityContext(UUID playerId, boolean secure) implements SecurityContext {

        @Override
        public Principal getUserPrincipal() {
            return playerId::toString;
        }

        @Override
        public boolean isUserInRole(String role) {
            return false;
        }

        @Override
        public boolean isSecure() {
            return secure;
        }

        @Override
        public String getAuthenticationScheme() {
            return "Bearer";
        }
    }
}

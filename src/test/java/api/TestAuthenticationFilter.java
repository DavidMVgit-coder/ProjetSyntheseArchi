package api;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.SecurityContext;

import java.security.Principal;
import java.util.Objects;
import java.util.function.Function;

@Priority(Priorities.AUTHENTICATION)
final class TestAuthenticationFilter implements ContainerRequestFilter {

    private static final String BEARER = "Bearer ";

    private final Function<String, String> playerIdOfToken;

    TestAuthenticationFilter() {
        this(token -> token);
    }

    TestAuthenticationFilter(Function<String, String> playerIdOfToken) {
        this.playerIdOfToken = Objects.requireNonNull(playerIdOfToken);
    }

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String authorization = requestContext.getHeaderString("Authorization");
        if (authorization == null || !authorization.startsWith(BEARER)) {
            return;
        }
        String playerId = playerIdOfToken.apply(authorization.substring(BEARER.length()));
        if (playerId == null) {
            return;
        }
        requestContext.setSecurityContext(new SecurityContext() {
            @Override
            public Principal getUserPrincipal() {
                return () -> playerId;
            }

            @Override
            public boolean isUserInRole(String role) {
                return false;
            }

            @Override
            public boolean isSecure() {
                return false;
            }

            @Override
            public String getAuthenticationScheme() {
                return "TEST";
            }
        });
    }
}

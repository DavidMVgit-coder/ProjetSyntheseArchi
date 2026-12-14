package game.api;

import api.security.AuthenticatedPlayer;
import game.application.getGame.GetGameUseCase;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;

import java.util.UUID;

@Path("/games")
@Produces(MediaType.APPLICATION_JSON)
public class GameResource {

    private final GetGameUseCase getGameUseCase;

    @Inject
    public GameResource(GetGameUseCase getGameUseCase) {
        this.getGameUseCase = getGameUseCase;
    }

    @GET
    @Path("/{gameId}")
    public GameResponse get(@PathParam("gameId") String gameId, @Context SecurityContext securityContext) {
        UUID playerId = AuthenticatedPlayer.idFrom(securityContext);
        return GameResponse.from(getGameUseCase.execute(gameId, playerId));
    }
}

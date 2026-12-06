package lobby.api;

import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;
import lobby.application.createLobby.CreateLobbyUseCase;
import lobby.application.leaveLobby.LeaveLobbyUseCase;
import lobby.application.selectHero.SelectHeroUseCase;
import lobby.application.startGame.StartGameUseCase;

import java.net.URI;
import java.security.Principal;
import java.util.UUID;

@Path("/lobbies")
@Produces(MediaType.APPLICATION_JSON)
public class LobbyResource {

    private final CreateLobbyUseCase createLobbyUseCase;
    private final LeaveLobbyUseCase leaveLobbyUseCase;
    private final SelectHeroUseCase selectHeroUseCase;
    private final StartGameUseCase startGameUseCase;

    @Inject
    public LobbyResource(CreateLobbyUseCase createLobbyUseCase, LeaveLobbyUseCase leaveLobbyUseCase,
            SelectHeroUseCase selectHeroUseCase, StartGameUseCase startGameUseCase) {
        this.createLobbyUseCase = createLobbyUseCase;
        this.leaveLobbyUseCase = leaveLobbyUseCase;
        this.selectHeroUseCase = selectHeroUseCase;
        this.startGameUseCase = startGameUseCase;
    }

    @POST
    public Response create(@Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        LobbyResponse response = LobbyResponse.from(createLobbyUseCase.execute(playerId));
        return Response.status(Response.Status.CREATED).entity(response).build();
    }

    @DELETE
    @Path("/{lobbyId}/players/{playerId}")
    public Response leave(@PathParam("lobbyId") UUID lobbyId,
            @PathParam("playerId") UUID playerId,
            @Context SecurityContext securityContext) {
        UUID authenticatedPlayerId = authenticatedPlayerId(securityContext);
        leaveLobbyUseCase.execute(lobbyId, playerId, authenticatedPlayerId);
        return Response.noContent().build();
    }

    @PUT
    @Path("/{lobbyId}/players/{playerId}/hero")
    @Consumes(MediaType.APPLICATION_JSON)
    public SelectHeroResponse selectHero(@PathParam("lobbyId") UUID lobbyId,
            @PathParam("playerId") UUID playerId,
            SelectHeroRequest request,
            @Context SecurityContext securityContext) {
        UUID authenticatedPlayerId = authenticatedPlayerId(securityContext);
        if (request == null || request.heroId() == null) {
            throw new BadRequestException("Le champ heroId est obligatoire.");
        }

        return SelectHeroResponse.from(
                selectHeroUseCase.execute(lobbyId, playerId, request.heroId(), authenticatedPlayerId));
    }

    @POST
    @Path("/{lobbyId}/game")
    public Response startGame(@PathParam("lobbyId") UUID lobbyId,
            @Context SecurityContext securityContext,
            @Context UriInfo uriInfo) {
        UUID authenticatedPlayerId = authenticatedPlayerId(securityContext);
        StartedGameResponse response = StartedGameResponse.from(
                startGameUseCase.execute(lobbyId, authenticatedPlayerId));
        URI location = uriInfo.getBaseUriBuilder().path("games").path(response.id()).build();
        return Response.created(location).entity(response).build();
    }

    private UUID authenticatedPlayerId(SecurityContext securityContext) {
        Principal principal = securityContext == null ? null : securityContext.getUserPrincipal();
        if (principal == null || principal.getName() == null) {
            throw new AuthenticationRequiredException();
        }

        String name = principal.getName();
        try {
            UUID playerId = UUID.fromString(name);
            if (!playerId.toString().equalsIgnoreCase(name)) {
                throw new AuthenticationRequiredException();
            }
            return playerId;
        } catch (IllegalArgumentException exception) {
            throw new AuthenticationRequiredException();
        }
    }
}

package lobby.api;

import api.security.AuthenticatedPlayer;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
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
import lobby.application.getLobby.GetLobbyUseCase;
import lobby.application.joinLobby.JoinLobbyUseCase;
import lobby.application.leaveLobby.LeaveLobbyUseCase;
import lobby.application.listLobbies.ListLobbiesUseCase;
import lobby.application.selectHero.SelectHeroUseCase;
import lobby.application.startGame.StartGameUseCase;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Path("/lobbies")
@Produces(MediaType.APPLICATION_JSON)
public class LobbyResource {

    private final CreateLobbyUseCase createLobbyUseCase;
    private final JoinLobbyUseCase joinLobbyUseCase;
    private final LeaveLobbyUseCase leaveLobbyUseCase;
    private final SelectHeroUseCase selectHeroUseCase;
    private final StartGameUseCase startGameUseCase;
    private final ListLobbiesUseCase listLobbiesUseCase;
    private final GetLobbyUseCase getLobbyUseCase;

    @Inject
    public LobbyResource(CreateLobbyUseCase createLobbyUseCase, JoinLobbyUseCase joinLobbyUseCase,
            LeaveLobbyUseCase leaveLobbyUseCase, SelectHeroUseCase selectHeroUseCase,
            StartGameUseCase startGameUseCase, ListLobbiesUseCase listLobbiesUseCase,
            GetLobbyUseCase getLobbyUseCase) {
        this.createLobbyUseCase = createLobbyUseCase;
        this.joinLobbyUseCase = joinLobbyUseCase;
        this.leaveLobbyUseCase = leaveLobbyUseCase;
        this.selectHeroUseCase = selectHeroUseCase;
        this.startGameUseCase = startGameUseCase;
        this.listLobbiesUseCase = listLobbiesUseCase;
        this.getLobbyUseCase = getLobbyUseCase;
    }

    @GET
    public List<LobbySummaryResponse> list(@Context SecurityContext securityContext) {
        AuthenticatedPlayer.idFrom(securityContext);
        return listLobbiesUseCase.execute().stream().map(LobbySummaryResponse::from).toList();
    }

    @GET
    @Path("/{lobbyId}")
    public LobbyResponse get(@PathParam("lobbyId") UUID lobbyId, @Context SecurityContext securityContext) {
        AuthenticatedPlayer.idFrom(securityContext);
        return LobbyResponse.from(getLobbyUseCase.execute(lobbyId));
    }

    @POST
    public Response create(@Context SecurityContext securityContext, @Context UriInfo uriInfo) {
        UUID playerId = AuthenticatedPlayer.idFrom(securityContext);
        LobbyResponse response = LobbyResponse.from(createLobbyUseCase.execute(playerId));
        return Response.created(uriInfo.getAbsolutePathBuilder().path(response.id().toString()).build())
                .entity(response)
                .build();
    }

    @POST
    @Path("/{lobbyId}/players")
    public Response join(@PathParam("lobbyId") UUID lobbyId,
            @Context SecurityContext securityContext, @Context UriInfo uriInfo) {
        UUID playerId = AuthenticatedPlayer.idFrom(securityContext);
        LobbyResponse response = LobbyResponse.from(joinLobbyUseCase.execute(lobbyId, playerId));
        URI location = uriInfo.getAbsolutePathBuilder().path(playerId.toString()).build();
        return Response.created(location).entity(response).build();
    }

    @DELETE
    @Path("/{lobbyId}/players/{playerId}")
    public Response leave(@PathParam("lobbyId") UUID lobbyId,
            @PathParam("playerId") UUID playerId,
            @Context SecurityContext securityContext) {
        UUID authenticatedPlayerId = AuthenticatedPlayer.idFrom(securityContext);
        leaveLobbyUseCase.execute(lobbyId, playerId, authenticatedPlayerId);
        return Response.noContent().build();
    }

    @PUT
    @Path("/{lobbyId}/players/{playerId}/hero")
    @Consumes(MediaType.APPLICATION_JSON)
    public LobbyResponse selectHero(@PathParam("lobbyId") UUID lobbyId,
                                    @PathParam("playerId") UUID playerId,
                                    SelectHeroRequest request,
                                    @Context SecurityContext securityContext) {
        UUID authenticatedPlayerId = AuthenticatedPlayer.idFrom(securityContext);
        if (request == null || request.heroId() == null) {
            throw new BadRequestException("Le champ heroId est obligatoire.");
        }

        return LobbyResponse.from(
                selectHeroUseCase.execute(lobbyId, playerId, request.heroId(), authenticatedPlayerId));
    }

    @POST
    @Path("/{lobbyId}/game")
    public Response startGame(@PathParam("lobbyId") UUID lobbyId,
            @Context SecurityContext securityContext,
            @Context UriInfo uriInfo) {
        UUID authenticatedPlayerId = AuthenticatedPlayer.idFrom(securityContext);
        StartedGameResponse response = StartedGameResponse.from(
                startGameUseCase.execute(lobbyId, authenticatedPlayerId));
        URI location = uriInfo.getBaseUriBuilder().path("games").path(response.id()).build();
        return Response.created(location).entity(response).build();
    }
}

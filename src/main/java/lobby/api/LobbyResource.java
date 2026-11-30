package lobby.api;

import jakarta.inject.Inject;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import lobby.application.createLobby.CreateLobbyUseCase;
import lobby.application.getLobby.GetLobbyUseCase;
import lobby.application.leaveLobby.LeaveLobbyUseCase;
import lobby.application.listLobbies.ListLobbiesUseCase;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@Path("/lobbies")
@Produces(MediaType.APPLICATION_JSON)
public class LobbyResource {

    private final CreateLobbyUseCase createLobbyUseCase;
    private final LeaveLobbyUseCase leaveLobbyUseCase;
    private final ListLobbiesUseCase listLobbiesUseCase;
    private final GetLobbyUseCase getLobbyUseCase;

    @Inject
    public LobbyResource(CreateLobbyUseCase createLobbyUseCase, LeaveLobbyUseCase leaveLobbyUseCase,
            ListLobbiesUseCase listLobbiesUseCase, GetLobbyUseCase getLobbyUseCase) {
        this.createLobbyUseCase = createLobbyUseCase;
        this.leaveLobbyUseCase = leaveLobbyUseCase;
        this.listLobbiesUseCase = listLobbiesUseCase;
        this.getLobbyUseCase = getLobbyUseCase;
    }

    @GET
    public List<LobbySummaryResponse> list(@Context SecurityContext securityContext) {
        authenticatedPlayerId(securityContext);
        return listLobbiesUseCase.execute().stream().map(LobbySummaryResponse::from).toList();
    }

    @GET
    @Path("/{lobbyId}")
    public LobbyResponse get(@PathParam("lobbyId") UUID lobbyId, @Context SecurityContext securityContext) {
        authenticatedPlayerId(securityContext);
        return LobbyResponse.from(getLobbyUseCase.execute(lobbyId));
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

package api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import hero.infrastructure.InMemoryHeroRepository;
import lobby.domain.Lobby;
import lobby.infrastructure.InMemoryActiveGames;
import lobby.infrastructure.InMemoryHeroCatalog;
import lobby.infrastructure.InMemoryLobbyRepository;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JoinLobbyApiHttpTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final InMemoryLobbyRepository lobbies = new InMemoryLobbyRepository();
    private HttpServer server;
    private HttpClient client;
    private URI baseUri;

    @BeforeEach
    void startApi() {
        ApiConfiguration configuration = new ApiConfiguration(new InMemoryHeroRepository(),
                new InMemoryHeroCatalog(), new InMemoryActiveGames(), lobbies);
        server = GrizzlyHttpServerFactory.createHttpServer(URI.create("http://127.0.0.1:0/"), configuration);
        baseUri = URI.create("http://127.0.0.1:" + server.getListeners().iterator().next().getPort());
        client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(TIMEOUT).build();
    }

    @AfterEach
    void stopApi() {
        client.close();
        server.shutdownNow();
    }

    @Test
    void joinsAsTheAuthenticatedPlayerAndReturnsTheUpdatedLobby() throws Exception {
        Session host = registerAndLogin("Aria");
        Session guest = registerAndLogin("Bram");
        String lobbyId = createLobby(host);

        HttpResponse<String> response = join(lobbyId, guest.token());

        assertEquals(201, response.statusCode(), response.body());
        assertEquals(baseUri + "/lobbies/" + lobbyId + "/players/" + guest.playerId(),
                response.headers().firstValue("Location").orElseThrow());
        assertTrue(response.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
        JsonNode lobby = JSON.readTree(response.body());
        assertEquals(lobbyId, lobby.path("id").asText());
        assertEquals(host.playerId(), lobby.path("hostId").asText());
        assertEquals("OPEN", lobby.path("state").asText());
        assertEquals(2, lobby.path("availableSeats").asInt());
        assertEquals(2, lobby.path("players").size());
        assertPlayer(lobby.path("players").get(0), host.playerId(), "Aria");
        assertPlayer(lobby.path("players").get(1), guest.playerId(), "Bram");

        HttpResponse<String> detail = send(request("/lobbies/" + lobbyId).GET(), host.token());
        assertEquals(200, detail.statusCode(), detail.body());
        assertEquals(lobby, JSON.readTree(detail.body()));
    }

    @Test
    void missingOrInvalidTokensAreRejectedBeforeLookingUpTheLobby() throws Exception {
        String lobbyId = UUID.randomUUID().toString();

        assertError(join(lobbyId, null), 401, "NOT_AUTHENTICATED");
        assertError(join(lobbyId, "jeton-invalide"), 401, "NOT_AUTHENTICATED");
    }

    @Test
    void anUnknownLobbyGets404() throws Exception {
        Session guest = registerAndLogin("Bram");

        assertError(join(UUID.randomUUID().toString(), guest.token()), 404, "LOBBY_NOT_FOUND");
    }

    @Test
    void theHostCannotJoinTheirOwnLobby() throws Exception {
        Session host = registerAndLogin("Aria");
        String lobbyId = createLobby(host);

        assertError(join(lobbyId, host.token()), 409, "ALREADY_MEMBER");
    }

    @Test
    void distinguishesJoiningTwiceFromJoiningAnotherOpenLobby() throws Exception {
        String first = createLobby(registerAndLogin("Aria"));
        String second = createLobby(registerAndLogin("Cleo"));
        Session guest = registerAndLogin("Bram");
        assertEquals(201, join(first, guest.token()).statusCode());

        assertError(join(first, guest.token()), 409, "ALREADY_MEMBER");
        assertError(join(second, guest.token()), 409, "ALREADY_IN_LOBBY");

        assertEquals(204, leave(first, guest).statusCode());
        assertEquals(201, join(second, guest.token()).statusCode());
    }

    @Test
    void acceptsFourPlayersAndRefusesTheFifth() throws Exception {
        String lobbyId = createLobby(registerAndLogin("Aria"));
        for (String name : new String[]{"Bram", "Cleo", "Dara"}) {
            HttpResponse<String> response = join(lobbyId, registerAndLogin(name).token());
            assertEquals(201, response.statusCode(), response.body());
        }

        assertError(join(lobbyId, registerAndLogin("Evan").token()), 409, "LOBBY_FULL");
    }

    @Test
    void cannotJoinALobbyWhoseGameHasStarted() throws Exception {
        UUID host = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        Lobby lobby = new Lobby(host);
        lobby.join(member);
        lobby.selectHero(host, UUID.randomUUID());
        lobby.selectHero(member, UUID.randomUUID());
        lobby.startGame(host);
        lobbies.create(lobby);

        assertError(join(lobby.getId().toString(), registerAndLogin("Cleo").token()), 409, "GAME_ALREADY_STARTED");
    }

    @Test
    void aLobbyIsNotFoundAfterTheLastMemberLeaves() throws Exception {
        Session host = registerAndLogin("Aria");
        String lobbyId = createLobby(host);
        assertEquals(204, leave(lobbyId, host).statusCode());

        assertError(join(lobbyId, host.token()), 404, "LOBBY_NOT_FOUND");
    }

    private Session registerAndLogin(String pseudonym) throws Exception {
        String email = pseudonym + "@mail.com";
        String account = """
                {"pseudonym":"%s","email":"%s","password":"dragon-2026"}
                """.formatted(pseudonym, email);
        postJson("/players", account);
        JsonNode session = postJson("/sessions", """
                {"email":"%s","password":"dragon-2026"}
                """.formatted(email));
        return new Session(session.get("playerId").asText(), session.get("token").asText());
    }

    private JsonNode postJson(String path, String body) throws Exception {
        HttpResponse<String> response = send(request(path).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)), null);
        assertEquals(201, response.statusCode(), response.body());
        return JSON.readTree(response.body());
    }

    private String createLobby(Session host) throws Exception {
        HttpResponse<String> response = send(request("/lobbies").POST(HttpRequest.BodyPublishers.noBody()),
                host.token());
        assertEquals(201, response.statusCode(), response.body());
        return JSON.readTree(response.body()).get("id").asText();
    }

    private HttpResponse<String> join(String lobbyId, String token) throws Exception {
        return send(request("/lobbies/" + lobbyId + "/players").POST(HttpRequest.BodyPublishers.noBody()), token);
    }

    private HttpResponse<String> leave(String lobbyId, Session player) throws Exception {
        return send(request("/lobbies/" + lobbyId + "/players/" + player.playerId()).DELETE(), player.token());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(baseUri.resolve(path)).timeout(TIMEOUT);
    }

    private HttpResponse<String> send(HttpRequest.Builder request, String token) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private void assertPlayer(JsonNode player, String playerId, String pseudonym) {
        assertEquals(playerId, player.path("playerId").asText());
        assertEquals(pseudonym, player.path("pseudonym").asText());
        assertTrue(player.path("hero").isNull());
        assertFalse(player.has("email"));
    }

    private void assertError(HttpResponse<String> response, int status, String code) throws Exception {
        assertEquals(status, response.statusCode(), response.body());
        JsonNode error = JSON.readTree(response.body());
        assertEquals(code, error.path("error").asText());
        assertFalse(error.path("description").asText().isBlank());
    }

    private record Session(String playerId, String token) {
    }
}

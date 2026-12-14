package api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import hero.infrastructure.InMemoryHeroRepository;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.SecurityContext;
import lobby.application.port.HeroSummary;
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
import java.security.Principal;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StartGameApiHttpTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final UUID ALICE = UUID.fromString("8feadfd3-8280-4d70-8770-fc28c6641c22");
    private static final UUID BOB = UUID.fromString("a8bf2f4e-7551-4fb4-bddf-0ee2d921d101");

    private HttpServer server;
    private HttpClient client;
    private String baseUrl;
    private InMemoryHeroCatalog heroCatalog;
    private InMemoryLobbyRepository lobbyRepository;

    @BeforeEach
    void startApi() {
        heroCatalog = new InMemoryHeroCatalog();
        lobbyRepository = new InMemoryLobbyRepository();
        ApiConfiguration configuration =
                new ApiConfiguration(new InMemoryHeroRepository(), heroCatalog, new InMemoryActiveGames(),
                        lobbyRepository);
        configuration.register(new TestAuthenticationFilter());
        server = GrizzlyHttpServerFactory.createHttpServer(URI.create("http://127.0.0.1:0/"), configuration);
        int port = server.getListeners().iterator().next().getPort();
        baseUrl = "http://127.0.0.1:" + port;
        client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
    }

    @AfterEach
    void stopApi() {
        client.close();
        server.shutdownNow();
    }

    @Test
    void theHostStartsTheGameWithTheSelectedHeroesAtFullHealth() throws Exception {
        JsonNode thorin = createHero("Thorin", "DWARF", "WARRIOR", ALICE);
        JsonNode eldrin = createHero("Eldrin", "ELF", "RANGER", BOB);
        String lobbyId = createLobby("alice");
        join(lobbyId, BOB);
        selectHero(lobbyId, ALICE, thorin, "alice");
        selectHero(lobbyId, BOB, eldrin, "bob");

        HttpResponse<String> response = startGame(lobbyId, "alice");

        assertEquals(201, response.statusCode(), response.body());
        JsonNode game = JSON.readTree(response.body());
        assertEquals("g-1", game.path("id").asText());
        assertTrue(response.headers().firstValue("Location").orElse("").endsWith("/games/g-1"));
        assertEquals(lobbyId, game.path("lobbyId").asText());
        assertEquals("FREE_FOR_ALL", game.path("mode").asText());
        assertEquals("IN_PROGRESS", game.path("state").asText());
        assertTrue(game.path("winnerHeroId").isNull());
        assertEquals(2, game.path("heroes").size());
        assertHero(game.path("heroes").get(0), ALICE, thorin);
        assertHero(game.path("heroes").get(1), BOB, eldrin);
    }

    @Test
    void onlyTheHostCanStartTheGame() throws Exception {
        String lobbyId = readyLobby();

        assertError(startGame(lobbyId, "bob"), 403, "NOT_HOST");
    }

    @Test
    void anUnknownLobbyGets404() throws Exception {
        assertError(startGame(UUID.randomUUID().toString(), "alice"), 404, "LOBBY_NOT_FOUND");
    }

    @Test
    void aLobbyWithASinglePlayerCannotStart() throws Exception {
        JsonNode thorin = createHero("Thorin", "DWARF", "WARRIOR", ALICE);
        String lobbyId = createLobby("alice");
        selectHero(lobbyId, ALICE, thorin, "alice");

        assertError(startGame(lobbyId, "alice"), 409, "NOT_ENOUGH_PLAYERS");
    }

    @Test
    void everyMemberMustHaveSelectedAHero() throws Exception {
        JsonNode thorin = createHero("Thorin", "DWARF", "WARRIOR", ALICE);
        String lobbyId = createLobby("alice");
        join(lobbyId, BOB);
        selectHero(lobbyId, ALICE, thorin, "alice");

        assertError(startGame(lobbyId, "alice"), 409, "PLAYERS_NOT_READY");
    }

    @Test
    void aStartedGameCannotBeStartedAgain() throws Exception {
        String lobbyId = readyLobby();
        assertEquals(201, startGame(lobbyId, "alice").statusCode());

        assertError(startGame(lobbyId, "alice"), 409, "GAME_ALREADY_STARTED");
    }

    @Test
    void afterTheStartNobodyCanLeaveOrChangeTheirHero() throws Exception {
        String lobbyId = readyLobby();
        JsonNode otherHero = createHero("Galad", "HUMAN", "WARRIOR", BOB);
        assertEquals(201, startGame(lobbyId, "alice").statusCode());

        HttpResponse<String> leave = send(HttpRequest.newBuilder(
                URI.create(baseUrl + "/lobbies/" + lobbyId + "/players/" + BOB)).DELETE(), "bob");
        assertError(leave, 409, "GAME_ALREADY_STARTED");
        assertError(selectHero(lobbyId, BOB, otherHero, "bob"), 409, "GAME_ALREADY_STARTED");
    }

    @Test
    void anUnauthenticatedRequestGets401() throws Exception {
        String lobbyId = readyLobby();

        assertError(startGame(lobbyId, null), 401, "NOT_AUTHENTICATED");
    }

    private String readyLobby() throws Exception {
        JsonNode thorin = createHero("Thorin", "DWARF", "WARRIOR", ALICE);
        JsonNode eldrin = createHero("Eldrin", "ELF", "RANGER", BOB);
        String lobbyId = createLobby("alice");
        join(lobbyId, BOB);
        assertEquals(200, selectHero(lobbyId, ALICE, thorin, "alice").statusCode());
        assertEquals(200, selectHero(lobbyId, BOB, eldrin, "bob").statusCode());
        return lobbyId;
    }

    private JsonNode createHero(String name, String species, String heroClass, UUID owner) throws Exception {
        String body = "{\"name\":\"" + name + "\",\"species\":\"" + species + "\",\"heroClass\":\"" + heroClass
                + "\",\"abilities\":{\"strength\":12,\"dexterity\":12,\"constitution\":14,\"intelligence\":12,"
                + "\"wisdom\":12,\"charisma\":10}}";
        String token = ALICE.equals(owner) ? "alice" : "bob";
        HttpResponse<String> response = send(HttpRequest.newBuilder(URI.create(baseUrl + "/heroes"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)), token);
        assertEquals(201, response.statusCode(), response.body());
        JsonNode hero = JSON.readTree(response.body());
        heroCatalog.add(new HeroSummary(UUID.fromString(hero.path("id").asText()), name, owner));
        return hero;
    }

    private String createLobby(String token) throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(URI.create(baseUrl + "/lobbies"))
                .POST(HttpRequest.BodyPublishers.noBody()), token);
        assertEquals(201, response.statusCode(), response.body());
        return JSON.readTree(response.body()).path("id").asText();
    }

    private void join(String lobbyId, UUID playerId) {
        Lobby lobby = lobbyRepository.findById(UUID.fromString(lobbyId)).orElseThrow();
        lobby.join(playerId);
        lobbyRepository.save(lobby);
    }

    private HttpResponse<String> selectHero(String lobbyId, UUID playerId, JsonNode hero, String token)
            throws Exception {
        String body = "{\"heroId\":\"" + hero.path("id").asText() + "\"}";
        return send(HttpRequest.newBuilder(
                        URI.create(baseUrl + "/lobbies/" + lobbyId + "/players/" + playerId + "/hero"))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(body)), token);
    }

    private HttpResponse<String> startGame(String lobbyId, String token) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(baseUrl + "/lobbies/" + lobbyId + "/game"))
                .POST(HttpRequest.BodyPublishers.noBody()), token);
    }

    private HttpResponse<String> send(HttpRequest.Builder request, String token) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void assertHero(JsonNode inGame, UUID player, JsonNode hero) {
        assertEquals(hero.path("id").asText(), inGame.path("id").asText());
        assertEquals(hero.path("name").asText(), inGame.path("name").asText());
        assertEquals(player.toString(), inGame.path("playerId").asText());
        assertEquals(hero.path("level").asInt(), inGame.path("level").asInt());
        assertEquals(hero.path("maxHitPoints").asInt(), inGame.path("hitPoints").path("max").asInt());
        assertEquals(hero.path("maxHitPoints").asInt(), inGame.path("hitPoints").path("current").asInt());
    }

    private void assertError(HttpResponse<String> response, int status, String code) throws Exception {
        assertEquals(status, response.statusCode(), response.body());
        assertEquals(code, JSON.readTree(response.body()).path("code").asText());
    }

    @Priority(Priorities.AUTHENTICATION)
    private static final class TestAuthenticationFilter implements ContainerRequestFilter {

        private static final Map<String, String> IDENTITIES = Map.of(
                "Bearer alice", ALICE.toString(),
                "Bearer bob", BOB.toString());

        @Override
        public void filter(ContainerRequestContext requestContext) {
            String authorization = requestContext.getHeaderString("Authorization");
            String playerId = authorization == null ? null : IDENTITIES.get(authorization);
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
}

package api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.glassfish.grizzly.http.server.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SelectHeroEndToEndHttpTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final ObjectMapper JSON = new ObjectMapper();

    private HttpServer server;
    private HttpClient client;
    private String baseUrl;

    @BeforeEach
    void startApi() throws Exception {
        server = Main.startServer(URI.create("http://127.0.0.1:0/"));
        baseUrl = "http://127.0.0.1:" + server.getListeners().iterator().next().getPort();
        client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(TIMEOUT).build();
    }

    @AfterEach
    void stopApi() {
        client.close();
        server.shutdownNow();
    }

    @Test
    void aMemberSelectsAHeroCreatedThroughTheApiAndTheOthersSeeIt() throws Exception {
        Session aria = signUpAndLogIn("Aria", "aria@mail.com");
        Session bram = signUpAndLogIn("Bram", "bram@mail.com");
        String heroId = createHero(aria, "Thorin");
        String lobbyId = JSON.readTree(send("POST", "/lobbies", "", aria).body()).path("id").asText();
        assertEquals(201, send("POST", "/lobbies/" + lobbyId + "/players", "", bram).statusCode());

        HttpResponse<String> response = selectHero(lobbyId, aria, heroId);

        assertEquals(200, response.statusCode(), response.body());
        JsonNode seenByBram = JSON.readTree(send("GET", "/lobbies/" + lobbyId, null, bram).body());
        JsonNode host = seenByBram.path("players").get(0);
        assertEquals(aria.playerId(), host.path("playerId").asText());
        assertEquals(heroId, host.path("hero").path("id").asText());
        assertEquals("Thorin", host.path("hero").path("name").asText());
    }

    @Test
    void aPlayerCannotSelectTheHeroOfAnotherPlayer() throws Exception {
        Session aria = signUpAndLogIn("Aria", "aria@mail.com");
        Session bram = signUpAndLogIn("Bram", "bram@mail.com");
        String ariaHero = createHero(aria, "Thorin");
        String lobbyId = JSON.readTree(send("POST", "/lobbies", "", bram).body()).path("id").asText();

        HttpResponse<String> response = selectHero(lobbyId, bram, ariaHero);

        assertEquals(403, response.statusCode(), response.body());
        assertEquals("FORBIDDEN", JSON.readTree(response.body()).path("error").asText());
    }

    private Session signUpAndLogIn(String pseudonym, String email) throws Exception {
        String credentials = "\"email\":\"" + email + "\",\"password\":\"dragon-2026\"";
        assertEquals(201, send("POST", "/players",
                "{\"pseudonym\":\"" + pseudonym + "\"," + credentials + "}", null).statusCode());
        JsonNode session = JSON.readTree(send("POST", "/sessions", "{" + credentials + "}", null).body());
        return new Session(session.path("playerId").asText(), session.path("token").asText());
    }

    private String createHero(Session owner, String name) throws Exception {
        String body = """
                {"name": "%s", "species": "dwarf", "heroClass": "warrior",
                 "abilities": {"strength": 15, "dexterity": 12, "constitution": 14,
                               "intelligence": 10, "wisdom": 11, "charisma": 8}}
                """.formatted(name);
        HttpResponse<String> response = send("POST", "/heroes", body, owner);
        assertEquals(201, response.statusCode(), response.body());
        return JSON.readTree(response.body()).path("id").asText();
    }

    private HttpResponse<String> selectHero(String lobbyId, Session player, String heroId) throws Exception {
        return send("PUT", "/lobbies/" + lobbyId + "/players/" + player.playerId() + "/hero",
                "{\"heroId\":\"" + heroId + "\"}", player);
    }

    private HttpResponse<String> send(String method, String path, String body, Session session) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        if (session != null) {
            request.header("Authorization", "Bearer " + session.token());
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private record Session(String playerId, String token) {
    }
}

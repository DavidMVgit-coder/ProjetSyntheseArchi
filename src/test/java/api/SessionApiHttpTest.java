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
import static org.junit.jupiter.api.Assertions.assertFalse;

class SessionApiHttpTest {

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
        assertEquals(201, post("/players",
                "{\"pseudonym\":\"Aria\",\"email\":\"aria@mail.com\",\"password\":\"dragon-2026\"}", null)
                .statusCode());
    }

    @AfterEach
    void stopApi() {
        client.close();
        server.shutdownNow();
    }

    @Test
    void aPlayerLogsInWithEmailAndPassword() throws Exception {
        HttpResponse<String> response = login("aria@mail.com", "dragon-2026");

        assertEquals(201, response.statusCode(), response.body());
        JsonNode session = JSON.readTree(response.body());
        assertFalse(session.path("playerId").asText().isBlank());
        assertFalse(session.path("token").asText().isBlank());
        assertEquals(2, session.size());
    }

    @Test
    void theEmailIsRecognizedWhateverItsCase() throws Exception {
        assertEquals(201, login("ARIA@Mail.com", "dragon-2026").statusCode());
    }

    @Test
    void aRefusedLoginGivesTheSameErrorForAnUnknownEmailOrAWrongPassword() throws Exception {
        HttpResponse<String> wrongPassword = login("aria@mail.com", "mauvais-mot-de-passe");
        HttpResponse<String> unknownEmail = login("bram@mail.com", "dragon-2026");

        assertError(wrongPassword, 401, "INVALID_CREDENTIALS");
        assertError(unknownEmail, 401, "INVALID_CREDENTIALS");
        assertEquals(JSON.readTree(wrongPassword.body()).path("description"),
                JSON.readTree(unknownEmail.body()).path("description"));
    }

    @Test
    void thePseudonymIsNotALogin() throws Exception {
        assertError(login("Aria", "dragon-2026"), 401, "INVALID_CREDENTIALS");
    }

    @Test
    void aMissingFieldIsAnInvalidRequest() throws Exception {
        assertError(post("/sessions", "{\"email\":\"aria@mail.com\"}", null), 400, "INVALID_REQUEST");
    }

    @Test
    void theTokenIdentifiesThePlayerOnTheFollowingRequests() throws Exception {
        JsonNode session = JSON.readTree(login("aria@mail.com", "dragon-2026").body());
        String playerId = session.path("playerId").asText();
        String token = session.path("token").asText();

        HttpResponse<String> profile = get("/players/" + playerId, token);
        HttpResponse<String> lobby = post("/lobbies", "", token);

        assertEquals(200, profile.statusCode(), profile.body());
        assertEquals("Aria", JSON.readTree(profile.body()).path("pseudonym").asText());
        assertEquals(201, lobby.statusCode(), lobby.body());
        assertEquals(playerId, JSON.readTree(lobby.body()).path("hostId").asText());
    }

    @Test
    void withoutAValidTokenNoPlayerActionIsPossible() throws Exception {
        String playerId = JSON.readTree(login("aria@mail.com", "dragon-2026").body()).path("playerId").asText();

        assertError(get("/players/" + playerId, null), 401, "NOT_AUTHENTICATED");
        assertError(get("/players/" + playerId, "jeton-invente"), 401, "NOT_AUTHENTICATED");
        assertError(get("/heroes", "jeton-invente"), 401, "NOT_AUTHENTICATED");
        assertError(post("/lobbies", "", "jeton-invente"), 401, "NOT_AUTHENTICATED");
    }

    private HttpResponse<String> login(String email, String password) throws Exception {
        return post("/sessions", "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}", null);
    }

    private HttpResponse<String> post(String path, String body, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        return send(request, token);
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(baseUrl + path)).GET(), token);
    }

    private HttpResponse<String> send(HttpRequest.Builder request, String token) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.timeout(TIMEOUT).build(), HttpResponse.BodyHandlers.ofString());
    }

    private void assertError(HttpResponse<String> response, int status, String code) throws Exception {
        assertEquals(status, response.statusCode(), response.body());
        JsonNode error = JSON.readTree(response.body());
        assertEquals(code, error.path("error").asText());
        assertFalse(error.path("description").asText().isBlank());
        assertEquals(2, error.size());
    }
}

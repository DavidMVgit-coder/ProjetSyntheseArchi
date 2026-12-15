package api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import hero.infrastructure.InMemoryHeroRepository;
import lobby.infrastructure.InMemoryActiveGames;
import lobby.infrastructure.InMemoryHeroCatalog;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AddItemToInventoryApiHttpTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final String RANGER = """
            {"name":"Sora","species":"ELF","heroClass":"RANGER",
             "abilities":{"strength":10,"dexterity":15,"constitution":12,
                          "intelligence":13,"wisdom":14,"charisma":11}}
            """;

    private final InMemoryHeroRepository heroes = new InMemoryHeroRepository();
    private HttpServer server;
    private HttpClient client;
    private URI baseUri;
    private String ownerToken;
    private JsonNode initialHero;
    private String heroPath;
    private String inventoryPath;

    @BeforeEach
    void startApi() throws Exception {
        ApiConfiguration configuration = new ApiConfiguration(heroes, new InMemoryHeroCatalog(), new InMemoryActiveGames());
        server = GrizzlyHttpServerFactory.createHttpServer(URI.create("http://127.0.0.1:0/"), configuration);
        baseUri = URI.create("http://127.0.0.1:" + server.getListeners().iterator().next().getPort());
        client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(TIMEOUT).build();

        ownerToken = registerAndLogin("Aria");
        initialHero = assertJson(send("POST", "/heroes", RANGER, ownerToken), 201);
        heroPath = "/heroes/" + initialHero.get("id").asText();
        inventoryPath = heroPath + "/inventory";
    }

    @AfterEach
    void stopApi() {
        client.close();
        server.shutdownNow();
    }

    @Test
    void returnsTheUpdatedHeroWithoutAutomaticallyEquippingTheNewWeapon() throws Exception {
        JsonNode updated = add("dagger");

        assertEquals(initialHero.get("id"), updated.get("id"));
        assertEquals(List.of("bow", "leather-armor", "dagger"), ids(updated.get("inventory")));
        assertEquals("bow", updated.get("weapon").get("id").asText());
        assertEquals("leather-armor", updated.get("armor").get("id").asText());
        assertEquals(updated, getHero());

        JsonNode equipped = assertJson(send("PUT", heroPath + "/weapon", equipment("dagger"), ownerToken), 200);
        assertEquals("dagger", equipped.get("weapon").get("id").asText());
        assertEquals(updated.get("inventory"), equipped.get("inventory"));
    }

    @Test
    void keepsTwoCopiesOfTheSameEquipment() throws Exception {
        add("dagger");
        JsonNode updated = add("dagger");

        assertEquals(List.of("bow", "leather-armor", "dagger", "dagger"), ids(updated.get("inventory")));
        assertEquals("Dague", updated.get("inventory").get(3).get("name").asText());
        assertEquals(updated, getHero());
    }

    @Test
    void aRangerCanOwnAnAxeButCannotEquipIt() throws Exception {
        JsonNode updated = add("axe");
        assertEquals("axe", updated.get("inventory").get(2).get("id").asText());

        assertError(send("PUT", heroPath + "/weapon", equipment("axe"), ownerToken), 422, "EQUIPMENT_NOT_ALLOWED");

        assertEquals("bow", updated.get("weapon").get("id").asText());
        assertEquals(updated, getHero());
    }

    @Test
    void aPotionAddedToTheInventoryCanBeDrunkAndIsConsumed() throws Exception {
        UUID heroId = UUID.fromString(initialHero.get("id").asText());
        heroes.fetchById(heroId).orElseThrow().takeDamage(3);
        JsonNode updated = add("healing-potion");
        assertEquals("healing-potion", updated.get("inventory").get(2).get("id").asText());

        JsonNode result = assertJson(send("POST", heroPath + "/item-uses", equipment("healing-potion"), ownerToken), 200);

        assertEquals("healing-potion", result.get("equipmentId").asText());
        assertEquals(3, result.get("healed").asInt());
        assertEquals(initialHero.get("hitPoints").get("max"), result.get("hitPoints").get("current"));
        assertEquals(initialHero, getHero());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"name\":\"axe\"}", "{\"equipmentId\":null}", "{\"equipmentId\":\"  \"}"})
    void requiresAnEquipmentId(String body) throws Exception {
        assertError(send("POST", inventoryPath, body, ownerToken), 400, "INVALID_REQUEST");
        assertEquals(initialHero, getHero());
    }

    @Test
    void rejectsMissingAndInvalidTokens() throws Exception {
        assertError(send("POST", inventoryPath, equipment("axe"), null), 401, "NOT_AUTHENTICATED");
        assertError(send("POST", inventoryPath, equipment("axe"), "invalid-token"), 401, "NOT_AUTHENTICATED");
        assertEquals(initialHero, getHero());
    }

    @Test
    void anotherPlayerCannotAddAnItem() throws Exception {
        String otherToken = registerAndLogin("Bram");

        assertError(send("POST", inventoryPath, equipment("dagger"), otherToken), 403, "FORBIDDEN");
        assertEquals(initialHero, getHero());
    }

    @Test
    void rejectsAnUnknownHero() throws Exception {
        String path = "/heroes/" + UUID.randomUUID() + "/inventory";
        assertError(send("POST", path, equipment("axe"), ownerToken), 404, "HERO_NOT_FOUND");
    }

    @Test
    void rejectsAnEquipmentIdMissingFromTheCatalog() throws Exception {
        assertError(send("POST", inventoryPath, equipment("unknown"), ownerToken), 404, "EQUIPMENT_NOT_FOUND");
        assertEquals(initialHero, getHero());
    }

    @Test
    void theTenItemLimitIncludesBothPiecesOfStartingEquipment() throws Exception {
        for (int i = 0; i < 8; i++) {
            add("healing-potion");
        }
        JsonNode full = getHero();
        assertEquals(10, full.get("inventory").size());

        assertError(send("POST", inventoryPath, equipment("dagger"), ownerToken), 409, "INVENTORY_FULL");
        assertEquals(full, getHero());
    }

    private String registerAndLogin(String pseudonym) throws Exception {
        var credentials = JSON.createObjectNode()
                .put("email", pseudonym + "@mail.com")
                .put("password", "dragon-2026");
        var account = credentials.deepCopy().put("pseudonym", pseudonym);
        assertJson(send("POST", "/players", account.toString(), null), 201);
        return assertJson(send("POST", "/sessions", credentials.toString(), null), 201).get("token").asText();
    }

    private JsonNode add(String equipmentId) throws Exception {
        return assertJson(send("POST", inventoryPath, equipment(equipmentId), ownerToken), 201);
    }

    private String equipment(String id) {
        return JSON.createObjectNode().put("equipmentId", id).toString();
    }

    private JsonNode getHero() throws Exception {
        return assertJson(send("GET", heroPath, null, ownerToken), 200);
    }

    private HttpResponse<String> send(String method, String path, String body, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve(path)).timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode assertJson(HttpResponse<String> response, int status) throws Exception {
        assertEquals(status, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
        return JSON.readTree(response.body());
    }

    private void assertError(HttpResponse<String> response, int status, String code) throws Exception {
        assertEquals(code, assertJson(response, status).get("error").asText());
    }

    private static List<String> ids(JsonNode items) {
        List<String> ids = new ArrayList<>();
        items.forEach(item -> ids.add(item.path("id").asText()));
        return ids;
    }
}

package api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import hero.domain.Characteristic;
import hero.domain.Hero;
import hero.domain.HeroClass;
import hero.domain.HeroFactory;
import hero.domain.HeroName;
import hero.domain.Species;
import hero.infrastructure.InMemoryHeroRepository;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.SecurityContext;
import lobby.infrastructure.InMemoryActiveGames;
import lobby.infrastructure.InMemoryHeroCatalog;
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
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EquipHeroApiHttpTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final UUID ALICE = UUID.fromString("8feadfd3-8280-4d70-8770-fc28c6641c22");
    private static final UUID BOB = UUID.fromString("a8bf2f4e-7551-4fb4-bddf-0ee2d921d101");

    private HttpServer server;
    private HttpClient client;
    private String baseUrl;
    private Hero thorin;

    @BeforeEach
    void startApi() {
        InMemoryHeroRepository heroRepository = new InMemoryHeroRepository();
        thorin = HeroFactory.createHeroLevel1(ALICE, new HeroName("Thorin"), Species.DWARF, HeroClass.WARRIOR, values());
        thorin.addToInventory("dagger");
        thorin.addToInventory("leather-armor");
        thorin.addToInventory("bow");
        heroRepository.create(thorin);

        ApiConfiguration configuration = new ApiConfiguration(heroRepository,
                new InMemoryHeroCatalog(), new InMemoryActiveGames());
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
    void theOwnerEquipsAWeapon() throws Exception {
        HttpResponse<String> response = equip("weapon", "{\"equipmentId\": \"dagger\"}", "alice");

        assertEquals(200, response.statusCode(), response.body());
        JsonNode hero = JSON.readTree(response.body());
        assertEquals("dagger", hero.path("weaponId").asText());
        assertEquals(3, hero.path("inventory").size());
    }

    @Test
    void theOwnerEquipsAnArmor() throws Exception {
        HttpResponse<String> response = equip("armor", "{\"equipmentId\": \"leather-armor\"}", "alice");

        assertEquals(200, response.statusCode(), response.body());
        assertEquals("leather-armor", JSON.readTree(response.body()).path("armorId").asText());
    }

    @Test
    void anotherPlayerGets403() throws Exception {
        assertError(equip("weapon", "{\"equipmentId\": \"dagger\"}", "bob"), 403, "FORBIDDEN");
    }

    @Test
    void anUnknownEquipmentGets404() throws Exception {
        assertError(equip("weapon", "{\"equipmentId\": \"laser-sword\"}", "alice"), 404, "EQUIPMENT_NOT_FOUND");
    }

    @Test
    void anItemNotInTheInventoryGets409() throws Exception {
        assertError(equip("weapon", "{\"equipmentId\": \"axe\"}", "alice"), 409, "ITEM_NOT_IN_INVENTORY");
    }

    @Test
    void aWeaponNotAllowedForTheClassGets422() throws Exception {
        assertError(equip("weapon", "{\"equipmentId\": \"bow\"}", "alice"), 422, "EQUIPMENT_NOT_ALLOWED");
    }

    @Test
    void aWeaponWornAsArmorGets422() throws Exception {
        assertError(equip("armor", "{\"equipmentId\": \"dagger\"}", "alice"), 422, "EQUIPMENT_NOT_ALLOWED");
    }

    @Test
    void aMissingEquipmentIdGets400() throws Exception {
        assertError(equip("weapon", "{}", "alice"), 400, "INVALID_REQUEST");
    }

    @Test
    void anUnknownHeroGets404() throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                        URI.create(baseUrl + "/heroes/" + UUID.randomUUID() + "/weapon"))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString("{\"equipmentId\": \"dagger\"}"));
        assertError(send(request, "alice"), 404, "HERO_NOT_FOUND");
    }

    @Test
    void anUnauthenticatedPlayerGets401() throws Exception {
        assertError(equip("weapon", "{\"equipmentId\": \"dagger\"}", null), 401, "AUTHENTICATION_REQUIRED");
    }

    private HttpResponse<String> equip(String slot, String body, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                        URI.create(baseUrl + "/heroes/" + thorin.getHeroId() + "/" + slot))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(body));
        return send(request, token);
    }

    private HttpResponse<String> send(HttpRequest.Builder request, String token) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private void assertError(HttpResponse<String> response, int status, String code) throws Exception {
        assertEquals(status, response.statusCode(), response.body());
        JsonNode error = JSON.readTree(response.body());
        assertEquals(code, error.path("code").asText());
    }

    private static Map<Characteristic, Integer> values() {
        Map<Characteristic, Integer> values = new EnumMap<>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            values.put(characteristic, 10);
        }
        return values;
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

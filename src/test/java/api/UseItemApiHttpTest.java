package api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import game.infrastructure.InMemoryGameRepository;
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
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UseItemApiHttpTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String POTION = "{\"equipmentId\": \"healing-potion\"}";
    private static final UUID ALICE = UUID.fromString("8feadfd3-8280-4d70-8770-fc28c6641c22");
    private static final UUID BOB = UUID.fromString("a8bf2f4e-7551-4fb4-bddf-0ee2d921d101");

    private HttpServer server;
    private HttpClient client;
    private String baseUrl;
    private final Set<UUID> eliminatedHeroes = new HashSet<>();
    private Hero thorin;

    @BeforeEach
    void startApi() {
        InMemoryHeroRepository heroRepository = new InMemoryHeroRepository();
        thorin = HeroFactory.createHeroLevel1(ALICE, new HeroName("Thorin"), Species.DWARF, HeroClass.WARRIOR, values());
        thorin.addToInventory("healing-potion");
        thorin.addToInventory("dagger");
        thorin.addToInventory("leather-armor");
        heroRepository.create(thorin);

        ApiConfiguration configuration = new ApiConfiguration(heroRepository, new InMemoryHeroCatalog(),
                new InMemoryActiveGames(), new InMemoryLobbyRepository(), new InMemoryGameRepository(),
                eliminatedHeroes::contains);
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
    void theOwnerDrinksAPotionAndLearnsHowManyHitPointsWereRecovered() throws Exception {
        thorin.takeDamage(11);

        HttpResponse<String> response = useItem(POTION, "alice");

        assertEquals(200, response.statusCode(), response.body());
        JsonNode body = JSON.readTree(response.body());
        int healed = body.path("healed").asInt();
        assertEquals("healing-potion", body.path("equipmentId").asText());
        assertTrue(healed >= 4 && healed <= 10, "soin hors de 2d4 + 2 : " + healed);
        assertEquals(2 + healed, body.path("hitPoints").path("current").asInt());
        assertEquals(13, body.path("hitPoints").path("max").asInt());
        assertEquals(List.of("dagger", "leather-armor"), thorin.getInventory());
    }

    @Test
    void theSurplusIsLostButThePotionIsConsumed() throws Exception {
        HttpResponse<String> response = useItem(POTION, "alice");

        assertEquals(200, response.statusCode(), response.body());
        JsonNode body = JSON.readTree(response.body());
        assertEquals(0, body.path("healed").asInt());
        assertEquals(13, body.path("hitPoints").path("current").asInt());
        assertEquals(List.of("dagger", "leather-armor"), thorin.getInventory());
    }

    @Test
    void aMissingEquipmentIdGets400() throws Exception {
        assertError(useItem("{}", "alice"), 400, "INVALID_REQUEST");
    }

    @Test
    void anotherPlayerGets403() throws Exception {
        assertError(useItem(POTION, "bob"), 403, "FORBIDDEN");
    }

    @Test
    void anUnknownHeroGets404() throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                        URI.create(baseUrl + "/heroes/" + UUID.randomUUID() + "/item-uses"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(POTION));
        assertError(send(request, "alice"), 404, "HERO_NOT_FOUND");
    }

    @Test
    void anUnknownEquipmentGets404() throws Exception {
        assertError(useItem("{\"equipmentId\": \"elixir\"}", "alice"), 404, "EQUIPMENT_NOT_FOUND");
    }

    @Test
    void aHeroEliminatedFromAnOngoingGameGets409() throws Exception {
        eliminatedHeroes.add(thorin.getHeroId());

        assertError(useItem(POTION, "alice"), 409, "HERO_OUT_OF_COMBAT");
        assertEquals(List.of("healing-potion", "dagger", "leather-armor"), thorin.getInventory());
    }

    @Test
    void aPotionNotInTheInventoryGets409() throws Exception {
        useItem(POTION, "alice");

        assertError(useItem(POTION, "alice"), 409, "ITEM_NOT_IN_INVENTORY");
    }

    @Test
    void aWeaponGets422() throws Exception {
        assertError(useItem("{\"equipmentId\": \"dagger\"}", "alice"), 422, "ITEM_NOT_USABLE");
    }

    @Test
    void anArmorGets422() throws Exception {
        assertError(useItem("{\"equipmentId\": \"leather-armor\"}", "alice"), 422, "ITEM_NOT_USABLE");
    }

    @Test
    void anUnauthenticatedPlayerGets401() throws Exception {
        assertError(useItem(POTION, null), 401, "AUTHENTICATION_REQUIRED");
    }

    private HttpResponse<String> useItem(String body, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                        URI.create(baseUrl + "/heroes/" + thorin.getHeroId() + "/item-uses"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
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

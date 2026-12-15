package api;

import hero.domain.Characteristic;
import hero.domain.Hero;
import hero.domain.HeroClass;
import hero.domain.HeroFactory;
import hero.domain.HeroName;
import hero.domain.Species;
import hero.infrastructure.InMemoryHeroRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.Principal;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeroApiHttpTest {

    private static final UUID ALICE = UUID.fromString("8feadfd3-8280-4d70-8770-fc28c6641c22");
    private static final UUID BOB = UUID.fromString("a8bf2f4e-7551-4fb4-bddf-0ee2d921d101");

    private static final ObjectMapper JSON = new ObjectMapper();
    private static HttpServer server;
    private static HttpClient client;
    private static URI baseUri;
    private static InMemoryHeroRepository heroRepository;

    @BeforeEach
    void startApi() {
        heroRepository = new InMemoryHeroRepository();
        ApiConfiguration configuration = new ApiConfiguration(heroRepository,
                new InMemoryHeroCatalog(), new InMemoryActiveGames());
        configuration.register(new TestAuthenticationFilter());
        server = GrizzlyHttpServerFactory.createHttpServer(URI.create("http://127.0.0.1:0/"), configuration);
        int port = server.getListeners().iterator().next().getPort();
        baseUri = URI.create("http://127.0.0.1:" + port + "/");
        client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @AfterEach
    void stopApi() {
        if (client != null) {
            client.close();
        }
        if (server != null) {
            server.shutdownNow();
        }
    }

    @Test
    void h1RejectsCreationWithoutAuthentication() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(baseUri.resolve("heroes"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(validHero("Eowyn"))).build());
        assertError(response, 401, "NOT_AUTHENTICATED", "/heroes");
        assertTrue(heroRepository.findByOwnerId(ALICE).isEmpty());
    }

    @Test
    void h1RejectsMissingAbilitiesWithoutCreatingHero() throws Exception {
        ObjectNode body = (ObjectNode) JSON.readTree(validHero("Eowyn"));
        body.remove("abilities");
        assertError(post(body.toString()), 400, "INVALID_REQUEST", "/heroes");
        assertTrue(heroRepository.findByOwnerId(ALICE).isEmpty());
    }

    @Test
    void h1RejectsMissingAbilityWithoutCreatingHero() throws Exception {
        ObjectNode body = (ObjectNode) JSON.readTree(validHero("Eowyn"));
        ((ObjectNode) body.path("abilities")).remove("wisdom");
        assertError(post(body.toString()), 400, "INVALID_REQUEST", "/heroes");
        assertTrue(heroRepository.findByOwnerId(ALICE).isEmpty());
    }

    @Test
    void h1RejectsDuplicateNamesAcrossPlayersIgnoringCase() throws Exception {
        assertEquals(201, post(validHero("Thorin")).statusCode());
        HttpResponse<String> response = send(HttpRequest.newBuilder(baseUri.resolve("heroes"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer bob")
                .POST(HttpRequest.BodyPublishers.ofString(validHero("thorin"))).build());
        assertError(response, 409, "HERO_NAME_TAKEN", "/heroes");
    }

    @Test
    void h1RejectsUnsupportedHeroClass() throws Exception {
        ObjectNode body = (ObjectNode) JSON.readTree(validHero("Eowyn"));
        body.put("heroClass", "MAGE");
        assertError(post(body.toString()), 400, "INVALID_REQUEST", "/heroes");
        assertTrue(heroRepository.findByOwnerId(ALICE).isEmpty());
    }

    @Test
    void h1AcceptsAccentedNameAndAssignsOwner() throws Exception {
        HttpResponse<String> response = post(validHero("Éowyn"));
        assertEquals(201, response.statusCode(), response.body());
        JsonNode hero = JSON.readTree(response.body());
        assertEquals("Éowyn", hero.path("name").asText());
        assertTrue(response.headers().firstValue("Location").orElse("").contains(hero.path("id").asText()));
        assertEquals(1, JSON.readTree(getWithAuth("heroes", "alice").body()).size());
        assertEquals(0, JSON.readTree(getWithAuth("heroes", "bob").body()).size());
    }

    private static ObjectNode h1Body(String name) throws Exception {
        return (ObjectNode) JSON.readTree(validHero(name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "A", " Mage", "Mage ", "Mage123", "Thorin!", "ABCDEFGHIJKLMNOPQRSTUVWXYZABCDE"})
    void h1RejectsInvalidNames(String name) throws Exception {
        assertError(post(h1Body(name).toString()), 422, "INVALID_HERO_NAME", "/heroes");
        assertTrue(heroRepository.findByOwnerId(ALICE).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Jean Pierre", "Éowyn", "Jean  Pierre", "ABCDEFGHIJKLMNOPQRSTUVWXYZABCD"})
    void h1AcceptsValidNames(String name) throws Exception {
        assertEquals(201, post(h1Body(name).toString()).statusCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"HUMAN", "ELF", "DWARF", "ORC"})
    void h1AcceptsEverySpecies(String species) throws Exception {
        ObjectNode body = h1Body("Thorin");
        body.put("species", species);
        assertEquals(201, post(body.toString()).statusCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"WARRIOR", "RANGER"})
    void h1AcceptsBothClasses(String heroClass) throws Exception {
        ObjectNode body = h1Body("Thorin");
        body.put("heroClass", heroClass);
        assertEquals(201, post(body.toString()).statusCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"strength", "dexterity", "constitution", "intelligence", "wisdom", "charisma"})
    void h1RejectsEveryMissingAbility(String field) throws Exception {
        ObjectNode body = h1Body("Thorin");
        ((ObjectNode) body.path("abilities")).remove(field);
        assertError(post(body.toString()), 400, "INVALID_REQUEST", "/heroes");
        assertTrue(heroRepository.findByOwnerId(ALICE).isEmpty());
    }

    @ParameterizedTest
    @MethodSource("h1InvalidScores")
    void h1RejectsOutOfRangeAbilities(String field, int score) throws Exception {
        ObjectNode body = h1Body("Thorin");
        ((ObjectNode) body.path("abilities")).put(field, score);
        assertError(post(body.toString()), 422, "INVALID_ABILITY_SCORE", "/heroes");
        assertTrue(heroRepository.findByOwnerId(ALICE).isEmpty());
    }

    static Stream<Arguments> h1InvalidScores() {
        return Stream.of("strength", "dexterity", "constitution", "intelligence", "wisdom", "charisma")
                .flatMap(field -> Stream.of(2, 19).map(score -> Arguments.of(field, score)));
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 18})
    void h1AcceptsBoundaryAbilityScores(int score) throws Exception {
        ObjectNode body = h1Body("Thorin");
        ObjectNode abilities = (ObjectNode) body.path("abilities");
        for (String field : new String[]{"strength", "dexterity", "constitution", "intelligence", "wisdom", "charisma"}) {
            abilities.put(field, score);
        }
        assertEquals(201, post(body.toString()).statusCode());
    }

    @Test
    void h1DoesNotLimitTotalOfSixScores() throws Exception {
        ObjectNode body = h1Body("Thorin");
        ObjectNode abilities = (ObjectNode) body.path("abilities");
        for (String field : new String[]{"strength", "dexterity", "constitution", "intelligence", "wisdom", "charisma"}) {
            abilities.put(field, 18);
        }
        assertEquals(201, post(body.toString()).statusCode());
    }

    @Test
    void h1AppliesDwarfBonusAndInitializesWarriorHealthAndProgression() throws Exception {
        ObjectNode body = h1Body("Thorin");
        body.put("species", "DWARF");
        body.put("heroClass", "WARRIOR");
        ((ObjectNode) body.path("abilities")).put("strength", 15).put("constitution", 14);
        HttpResponse<String> response = post(body.toString());
        assertEquals(201, response.statusCode(), response.body());
        JsonNode hero = JSON.readTree(response.body());
        assertEquals(16, hero.path("abilities").path("strength").path("score").asInt());
        assertEquals(3, hero.path("abilities").path("strength").path("modifier").asInt());
        assertEquals(16, hero.path("abilities").path("constitution").path("score").asInt());
        assertEquals(3, hero.path("abilities").path("constitution").path("modifier").asInt());
        assertEquals(15, hero.path("hitPoints").path("max").asInt());
        assertEquals(15, hero.path("hitPoints").path("current").asInt());
        assertEquals(1, hero.path("level").asInt());
        assertEquals(0, hero.path("experience").asInt());
        assertEquals(JSON.readTree("{\"id\":\"longsword\",\"name\":\"Épée longue\"}"), hero.path("weapon"));
        assertEquals(JSON.readTree("{\"id\":\"chain-mail\",\"name\":\"Armure de mailles\"}"), hero.path("armor"));
        assertEquals(java.util.List.of("longsword", "chain-mail"), ids(hero.path("inventory")));
    }

    @Test
    void h1CapsSpeciesBonusAtTwenty() throws Exception {
        ObjectNode body = h1Body("Thorin");
        body.put("species", "ORC");
        ((ObjectNode) body.path("abilities")).put("strength", 18).put("intelligence", 3);
        HttpResponse<String> response = post(body.toString());
        assertEquals(201, response.statusCode(), response.body());
        JsonNode stats = JSON.readTree(response.body()).path("abilities");
        assertEquals(20, stats.path("strength").path("score").asInt());
        assertEquals(2, stats.path("intelligence").path("score").asInt());
        assertEquals(-4, stats.path("intelligence").path("modifier").asInt());
    }

    @Test
    void h1EquipsRangerWithBowAndLeatherArmor() throws Exception {
        HttpResponse<String> response = post(validHero("Legolas"));
        assertEquals(201, response.statusCode(), response.body());
        JsonNode hero = JSON.readTree(response.body());
        assertEquals("bow", hero.path("weapon").path("id").asText());
        assertEquals("leather-armor", hero.path("armor").path("id").asText());
        assertEquals(java.util.List.of("bow", "leather-armor"), ids(hero.path("inventory")));
    }

    @Test
    void h1CreatesMultipleHeroesForSameOwner() throws Exception {
        assertEquals(201, post(validHero("Aria")).statusCode());
        assertEquals(201, post(validHero("Luna")).statusCode());
        assertEquals(2, JSON.readTree(getWithAuth("heroes", "alice").body()).size());
    }

    @Test
    void createsHeroWithItsLocation() throws Exception {
        HttpResponse<String> created = post(validHero("Aria"));

        assertEquals(201, created.statusCode(), created.body());
        assertJson(created);
        JsonNode hero = JSON.readTree(created.body());
        String id = hero.path("id").asText();
        assertEquals(id, UUID.fromString(id).toString());
        assertEquals("Aria", hero.path("name").asText());
        assertEquals("ELF", hero.path("species").asText());
        assertEquals("RANGER", hero.path("heroClass").asText());
        assertEquals(1, hero.path("level").asInt());
        assertEquals(12, hero.size());
        assertTrue(hero.path("hitPoints").path("max").asInt() > 0);
        assertEquals(hero.path("hitPoints").path("max"), hero.path("hitPoints").path("current"));

        URI location = URI.create(created.headers().firstValue("Location").orElseThrow());
        assertEquals(baseUri.resolve("heroes/" + id), location);
    }

    @Test
    void readsItsOwnHeroSheet() throws Exception {
        Hero thorin = createOwnedHero(ALICE, "Thorin", Species.DWARF, HeroClass.WARRIOR);
        heroRepository.create(thorin);

        HttpResponse<String> fetched = getWithAuth("heroes/" + thorin.getHeroId(), "alice");

        assertEquals(200, fetched.statusCode(), fetched.body());
        assertJson(fetched);
        JsonNode hero = JSON.readTree(fetched.body());
        assertEquals(thorin.getHeroId().toString(), hero.path("id").asText());
        assertEquals("Thorin", hero.path("name").asText());
        assertEquals("DWARF", hero.path("species").asText());
        assertEquals("WARRIOR", hero.path("heroClass").asText());
        assertEquals(12, hero.size());
    }

    @Test
    void cannotReadTheHeroOfAnotherPlayer() throws Exception {
        Hero thorin = createOwnedHero(ALICE, "Thorin", Species.DWARF, HeroClass.WARRIOR);
        heroRepository.create(thorin);

        assertEquals(403, getWithAuth("heroes/" + thorin.getHeroId(), "bob").statusCode());
    }


    @Test
    void listsOnlyAuthenticatedPlayersHeroesInCreationOrderWithSummaryFields() throws Exception {
        Hero firstAlice = createOwnedHero(ALICE, "Aragorn", Species.HUMAN, HeroClass.WARRIOR);
        Hero bobHero = createOwnedHero(BOB, "Gandalf", Species.HUMAN, HeroClass.RANGER);
        Hero secondAlice = createOwnedHero(ALICE, "Legolas", Species.ELF, HeroClass.RANGER);

        heroRepository.create(firstAlice);
        heroRepository.create(bobHero);
        heroRepository.create(secondAlice);

        HttpResponse<String> response = getWithAuth("heroes", "alice");

        assertEquals(200, response.statusCode(), response.body());
        assertJson(response);
        JsonNode list = JSON.readTree(response.body());
        assertTrue(list.isArray());
        assertEquals(2, list.size());

        JsonNode hero1 = list.get(0);
        assertEquals(firstAlice.getHeroId().toString(), hero1.path("id").asText());
        assertEquals("Aragorn", hero1.path("name").asText());
        assertEquals("HUMAN", hero1.path("species").asText());
        assertEquals("WARRIOR", hero1.path("heroClass").asText());
        assertEquals(1, hero1.path("level").asInt());
        assertEquals(5, hero1.size());
        assertFalse(hero1.has("hitPoints"));
        assertFalse(hero1.has("inventory"));


        JsonNode hero2 = list.get(1);
        assertEquals(secondAlice.getHeroId().toString(), hero2.path("id").asText());
        assertEquals("Legolas", hero2.path("name").asText());
        assertEquals("ELF", hero2.path("species").asText());
        assertEquals("RANGER", hero2.path("heroClass").asText());
        assertEquals(1, hero2.path("level").asInt());
        assertEquals(5, hero2.size());
    }

    @Test
    void returnsEmptyListWhenAuthenticatedPlayerHasNoHeroes() throws Exception {
        UUID playerWithNoHeroes = UUID.randomUUID();
        HttpResponse<String> response = getWithAuth("heroes", playerWithNoHeroes.toString());

        assertEquals(200, response.statusCode(), response.body());
        assertJson(response);
        JsonNode list = JSON.readTree(response.body());
        assertTrue(list.isArray());
        assertEquals(0, list.size());
    }

    @Test
    void rejectsUnauthenticatedListHeroesRequest() throws Exception {
        assertError(get("heroes"), 401, "NOT_AUTHENTICATED", "/heroes");
    }


    @Test
    void readsAnAddedItemInTheHeroInventory() throws Exception {
        Hero sora = createOwnedHero(ALICE, "Sora", Species.ELF, HeroClass.RANGER);
        heroRepository.create(sora);
        URI heroLocation = baseUri.resolve("heroes/" + sora.getHeroId());

        HttpResponse<String> added = send(HttpRequest.newBuilder(URI.create(heroLocation + "/inventory"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer alice")
                .POST(HttpRequest.BodyPublishers.ofString("{\"equipmentId\":\"healing-potion\"}")).build());
        assertEquals(201, added.statusCode(), added.body());
        assertJson(added);
        JsonNode updatedHero = JSON.readTree(added.body());
        assertEquals(java.util.List.of("healing-potion"), ids(updatedHero.path("inventory")));

        HttpResponse<String> fetched = getWithAuth("heroes/" + sora.getHeroId(), "alice");
        assertEquals(200, fetched.statusCode(), fetched.body());
        assertEquals(JSON.readTree(fetched.body()), updatedHero);
    }

    @Test
    void rejectsDuplicateHeroNames() throws Exception {
        assertEquals(201, post(validHero("Luna")).statusCode());
        assertError(post(validHero("Luna")), 409, "HERO_NAME_TAKEN", "/heroes");
    }

    @Test
    void returnsNotFoundForAnUnknownHero() throws Exception {
        String path = "heroes/00000000-0000-0000-0000-000000000000";
        assertError(getWithAuth(path, "alice"), 404, "HERO_NOT_FOUND", "/" + path);
    }

    @Test
    void rejectsInvalidHeroIds() throws Exception {
        assertError(getWithAuth("heroes/not-a-uuid", "alice"), 400, "INVALID_REQUEST", "/heroes/not-a-uuid");
    }

    @ParameterizedTest
    @MethodSource("invalidHeroFields")
    void rejectsInvalidHeroData(String field, Object value) throws Exception {
        ObjectNode request = (ObjectNode) JSON.readTree(validHero("Invalid hero"));
        request.set(field, JSON.valueToTree(value));

        assertError(post(JSON.writeValueAsString(request)), 400, "INVALID_REQUEST", "/heroes");
    }

    static Stream<Arguments> invalidHeroFields() {
        return Stream.of(
                Arguments.of("name", null),
                Arguments.of("species", "UNKNOWN"),
                Arguments.of("species", null),
                Arguments.of("heroClass", "UNKNOWN"),
                Arguments.of("heroClass", "MAGE"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{\"name\":", "[]", "{\"strength\":\"abc\"}"})
    void rejectsMissingOrUnreadableRequestBodies(String body) throws Exception {
        assertError(post(body), 400, "INVALID_REQUEST", "/heroes");
    }

    @Test
    void preservesNotFoundForUnknownRoutes() throws Exception {
        assertError(get("unknown-route"), 404, "HTTP_ERROR", "/unknown-route");
    }

    @Test
    void preservesMethodNotAllowedAndTheAllowHeader() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(baseUri.resolve("heroes"))
                .PUT(HttpRequest.BodyPublishers.noBody()).build());

        assertError(response, 405, "HTTP_ERROR", "/heroes");
        assertTrue(response.headers().allValues("Allow").stream().anyMatch(value -> value.contains("POST")));
    }

    @Test
    void rejectsUnsupportedMediaTypes() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(baseUri.resolve("heroes"))
                .header("Content-Type", "text/plain")
                .POST(HttpRequest.BodyPublishers.ofString(validHero("Mira"))).build());

        assertError(response, 415, "HTTP_ERROR", "/heroes");
    }

    private static Hero createOwnedHero(UUID ownerId, String name, Species species, HeroClass heroClass) {
        Map<Characteristic, Integer> stats = new EnumMap<>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            stats.put(characteristic, 10);
        }
        return HeroFactory.createHeroLevel1(ownerId, new HeroName(name), species, heroClass, stats);
    }

    private static HttpResponse<String> post(String body) throws Exception {
        return send(HttpRequest.newBuilder(baseUri.resolve("heroes"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer alice")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build());
    }

    private static HttpResponse<String> get(String path) throws Exception {
        return send(HttpRequest.newBuilder(baseUri.resolve(path)).GET().build());
    }

    private static HttpResponse<String> getWithAuth(String path, String token) throws Exception {
        return send(HttpRequest.newBuilder(baseUri.resolve(path))
                .header("Authorization", "Bearer " + token)
                .GET().build());
    }

    private static HttpResponse<String> send(HttpRequest request) throws Exception {
        HttpRequest timedRequest = HttpRequest.newBuilder(request, (name, value) -> true)
                .timeout(Duration.ofSeconds(5)).build();
        return client.send(timedRequest, HttpResponse.BodyHandlers.ofString());
    }

    private static void assertError(HttpResponse<String> response, int status, String code, String path)
            throws Exception {
        assertEquals(status, response.statusCode(), response.body());
        assertJson(response);
        JsonNode error = JSON.readTree(response.body());
        assertEquals(code, error.path("error").asText());
        assertFalse(error.path("description").asText().isBlank());
    }

    private static void assertJson(HttpResponse<String> response) {
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"),
                () -> "Réponse attendue en JSON : " + response.headers().map() + " " + response.body());
    }

    private static String validHero(String name) {
        return """
                {
                  "name": "%s",
                  "species": "elf",
                  "heroClass": "ranger",
                  "abilities": {
                    "strength": 10,
                    "dexterity": 15,
                    "constitution": 12,
                    "intelligence": 13,
                    "wisdom": 14,
                    "charisma": 11
                  }
                }
                """.formatted(name);
    }

    @Priority(Priorities.AUTHENTICATION)
    private static final class TestAuthenticationFilter implements ContainerRequestFilter {

        private static final Map<String, String> PLAYERS = Map.of("alice", ALICE.toString(), "bob", BOB.toString());

        @Override
        public void filter(ContainerRequestContext requestContext) {
            String authorization = requestContext.getHeaderString("Authorization");
            if (authorization == null || !authorization.startsWith("Bearer ")) {
                return;
            }
            String token = authorization.substring("Bearer ".length());
            String playerId = PLAYERS.getOrDefault(token, token);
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

    private static java.util.List<String> ids(JsonNode items) {
        java.util.List<String> ids = new java.util.ArrayList<>();
        items.forEach(item -> ids.add(item.path("id").asText()));
        return ids;
    }
}

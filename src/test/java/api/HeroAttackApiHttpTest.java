package api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import game.application.checkElimination.CheckHeroEliminationUseCase;
import game.domain.Game;
import game.domain.Participant;
import game.infrastructure.InMemoryGameRepository;
import hero.domain.Characteristic;
import hero.domain.Hero;
import hero.domain.HeroClass;
import hero.domain.HeroFactory;
import hero.domain.HeroName;
import hero.domain.Species;
import hero.infrastructure.GameModuleCombatStatus;
import hero.infrastructure.InMemoryEquipmentCatalog;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.Principal;
import java.time.Duration;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedDeque;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeroAttackApiHttpTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final UUID attackerPlayer = UUID.randomUUID();
    private final UUID targetPlayer = UUID.randomUUID();
    private final InMemoryHeroRepository heroes = new InMemoryHeroRepository();
    private final Deque<DieRoll> rolls = new ConcurrentLinkedDeque<>();

    private HttpServer server;
    private HttpClient client;
    private URI baseUri;
    private Hero attacker;
    private Hero target;
    private Game game;

    @BeforeEach
    void startApi() {
        attacker = createHero(attackerPlayer, "Aria");
        target = createHero(targetPlayer, "Bram");
        attacker.addToInventory("dagger");
        attacker.equipWeapon(new InMemoryEquipmentCatalog().findById("dagger").orElseThrow());

        InMemoryGameRepository games = new InMemoryGameRepository();
        game = new Game(games.nextId(), UUID.randomUUID(), List.of(participant(attacker), participant(target)));
        games.create(game);
        ApiConfiguration configuration = new ApiConfiguration(heroes, new InMemoryHeroCatalog(),
                new InMemoryActiveGames(), new InMemoryLobbyRepository(), games,
                new GameModuleCombatStatus(new CheckHeroEliminationUseCase(games)), this::roll);
        configuration.register(new TestAuthenticationFilter());
        server = GrizzlyHttpServerFactory.createHttpServer(URI.create("http://127.0.0.1:0/"), configuration);
        int port = server.getListeners().iterator().next().getPort();
        baseUri = URI.create("http://127.0.0.1:" + port + "/");
        client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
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
    void successfulAttacksReturnTheDamageAndTrackTheHealthInTheGame() throws Exception {
        rolls.addAll(List.of(new DieRoll(20, 8), new DieRoll(4, 2), new DieRoll(20, 8), new DieRoll(4, 3)));

        assertResult(attack(attacker, target, attackerPlayer), true, false, 4, 8, "IN_PROGRESS");
        assertResult(attack(attacker, target, attackerPlayer), true, false, 5, 3, "IN_PROGRESS");

        assertEquals(3, hitPointsInGame(target));
        HttpResponse<String> profile = client.send(HttpRequest.newBuilder(baseUri.resolve("heroes/" + target.getHeroId()))
                .timeout(Duration.ofSeconds(5)).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, profile.statusCode(), profile.body());
        assertEquals(12, JSON.readTree(profile.body()).path("currentHitPoints").asInt());
    }

    @Test
    void theFinalAttackReportsZeroBeforeTheFinishedGameRestoresEveryHero() throws Exception {
        rolls.addAll(List.of(new DieRoll(20, 8), new DieRoll(4, 4),
                new DieRoll(20, 20), new DieRoll(4, 4), new DieRoll(4, 4)));

        assertResult(attack(attacker, target, attackerPlayer), true, false, 6, 6, "IN_PROGRESS");
        assertResult(attack(attacker, target, attackerPlayer), true, true, 10, 0, "FINISHED");
        assertError(attack(attacker, target, attackerPlayer), 409, "HERO_NOT_IN_GAME");

        HttpRequest request = HttpRequest.newBuilder(baseUri.resolve("games/" + game.getId().value()))
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", "Bearer " + targetPlayer)
                .GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), response.body());
        JsonNode finishedGame = JSON.readTree(response.body());
        assertEquals("FINISHED", finishedGame.path("state").asText());
        assertEquals(attacker.getHeroId().toString(), finishedGame.path("winnerHeroId").asText());
        assertEquals(300, attacker.getProgression().getExperience());
        assertEquals(List.of("dagger", "healing-potion"), attacker.getInventory());
        assertEquals(2, finishedGame.path("heroes").size());
        JsonNode winner = finishedGame.path("heroes").get(0);
        assertEquals(attacker.getHeroId().toString(), winner.path("id").asText());
        assertEquals(2, winner.path("level").asInt());
        assertEquals(18, winner.path("hitPoints").path("max").asInt());
        for (JsonNode hero : finishedGame.path("heroes")) {
            JsonNode hitPoints = hero.path("hitPoints");
            assertTrue(hitPoints.path("max").asInt() > 0);
            assertEquals(hitPoints.path("max").asInt(), hitPoints.path("current").asInt());
        }
    }

    @Test
    void aMissReturns200AndLeavesTheTargetsHealthIntact() throws Exception {
        rolls.add(new DieRoll(20, 1));

        assertResult(attack(attacker, target, attackerPlayer), false, false, 0, 12, "IN_PROGRESS");
        assertEquals(12, hitPointsInGame(target));
    }

    @Test
    void anAttackWithoutAWeaponReturns409AndLeavesTheTargetsHealthIntact() throws Exception {
        assertError(attack(target, attacker, targetPlayer), 409, "WEAPON_NOT_EQUIPPED");
        assertEquals(12, hitPointsInGame(attacker));
    }

    @Test
    void anUnknownAttackerOrTargetReturns404() throws Exception {
        UUID unknown = UUID.randomUUID();

        assertError(post(unknown.toString(), body(target.getHeroId()), attackerPlayer), 404, "HERO_NOT_FOUND");
        assertError(post(attacker.getHeroId().toString(), body(unknown), attackerPlayer), 404, "HERO_NOT_FOUND");
        assertEquals(12, hitPointsInGame(target));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "null", "{\"targetHeroId\":null}", "{\"targetHeroId\":\"1-1-1-1-1\"}",
            "{\"targetHeroId\":"})
    void anInvalidRequestBodyReturns400(String body) throws Exception {
        assertError(post(attacker.getHeroId().toString(), body, attackerPlayer), 400, "INVALID_REQUEST");
        assertEquals(12, hitPointsInGame(target));
    }

    @Test
    void anInvalidAttackerIdOrAnAttackOnTheSameHeroReturns400() throws Exception {
        assertError(post("not-a-uuid", body(target.getHeroId()), attackerPlayer), 400, "INVALID_REQUEST");
        assertError(attack(attacker, attacker, attackerPlayer), 400, "INVALID_REQUEST");
        assertEquals(12, hitPointsInGame(attacker));
    }

    @Test
    void anAttackOnAHeroOutsideTheGameReturns409() throws Exception {
        Hero other = createHero(UUID.randomUUID(), "Galen");

        assertError(attack(attacker, other, attackerPlayer), 409, "HEROES_NOT_IN_SAME_GAME");
        assertEquals(12, hitPointsInGame(target));
    }

    @Test
    void onlyTheAuthenticatedPlayerOfTheAttackingHeroCanAttack() throws Exception {
        assertError(attack(attacker, target, null), 401, "AUTHENTICATION_REQUIRED");
        assertError(attack(attacker, target, targetPlayer), 403, "FORBIDDEN");
        assertEquals(12, hitPointsInGame(target));
    }

    private int roll(int sides) {
        DieRoll next = rolls.pollFirst();
        assertNotNull(next, "Un dé a été lancé alors qu'aucun jet n'était prévu.");
        assertEquals(next.sides(), sides);
        return next.value();
    }

    private Hero createHero(UUID owner, String name) {
        var values = new EnumMap<Characteristic, Integer>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            values.put(characteristic, 10);
        }
        values.put(Characteristic.DEXTERITY, 13);
        Hero hero = HeroFactory.createHeroLevel1(owner, new HeroName(name), Species.HUMAN, HeroClass.WARRIOR, values);
        heroes.create(hero);
        return hero;
    }

    private int hitPointsInGame(Hero hero) {
        return game.findParticipant(hero.getHeroId()).orElseThrow().getCurrentHitPoints();
    }

    private static Participant participant(Hero hero) {
        return Participant.withFullHealth(hero.getOwnerId().orElseThrow(), hero.getHeroId(), hero.getName().getValue(),
                hero.getHealthPoints().getMaximum());
    }

    private HttpResponse<String> attack(Hero attacker, Hero target, UUID player) throws Exception {
        return post(attacker.getHeroId().toString(), body(target.getHeroId()), player);
    }

    private static String body(UUID targetId) {
        return "{\"targetHeroId\":\"" + targetId + "\"}";
    }

    private HttpResponse<String> post(String attackerId, String body, UUID player) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve("heroes/" + attackerId + "/attacks"))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (player != null) {
            request.header("Authorization", "Bearer " + player);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void assertResult(HttpResponse<String> response, boolean hit, boolean critical, int damage,
            int hitPoints, String gameState) throws Exception {
        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
        JsonNode expected = JSON.createObjectNode().put("hit", hit).put("critical", critical).put("damage", damage)
                .put("targetCurrentHitPoints", hitPoints).put("gameState", gameState);
        assertEquals(expected, JSON.readTree(response.body()));
    }

    private static void assertError(HttpResponse<String> response, int status, String code) throws Exception {
        assertEquals(status, response.statusCode(), response.body());
        JsonNode error = JSON.readTree(response.body());
        assertEquals(code, error.path("code").asText());
        assertEquals(response.uri().getPath(), error.path("path").asText());
    }

    private record DieRoll(int sides, int value) {
    }

    @Priority(Priorities.AUTHENTICATION)
    private static final class TestAuthenticationFilter implements ContainerRequestFilter {

        @Override
        public void filter(ContainerRequestContext requestContext) {
            String authorization = requestContext.getHeaderString("Authorization");
            if (authorization == null || !authorization.startsWith("Bearer ")) {
                return;
            }
            String playerId = authorization.substring("Bearer ".length());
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

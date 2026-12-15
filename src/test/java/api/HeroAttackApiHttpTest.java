package api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
import org.junit.jupiter.params.provider.CsvSource;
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
    private final InMemoryGameRepository games = new InMemoryGameRepository();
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

        assertResult(attack(attacker, target, attackerPlayer), expectedAttack(8, 12, "HIT", 4, 8));
        assertResult(attack(attacker, target, attackerPlayer), expectedAttack(8, 12, "HIT", 5, 3));

        assertEquals(3, hitPointsInGame(target));
        HttpResponse<String> profile = client.send(HttpRequest.newBuilder(baseUri.resolve("heroes/" + target.getHeroId()))
                .header("Authorization", "Bearer " + targetPlayer)
                .timeout(Duration.ofSeconds(5)).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, profile.statusCode(), profile.body());
        assertEquals(12, JSON.readTree(profile.body()).path("currentHitPoints").asInt());
    }

    @Test
    void theFinalAttackReportsZeroBeforeTheFinishedGameRestoresEveryHero() throws Exception {
        rolls.addAll(List.of(new DieRoll(20, 8), new DieRoll(4, 4),
                new DieRoll(20, 20), new DieRoll(4, 4), new DieRoll(4, 4)));

        assertResult(attack(attacker, target, attackerPlayer), expectedAttack(8, 12, "HIT", 6, 6));
        ObjectNode expected = expectedAttack(20, 24, "CRITICAL_HIT", 10, 0)
                .put("targetDefeated", true)
                .put("experienceGained", 300)
                .put("gameState", "FINISHED");
        expected.putObject("itemGained").put("id", "healing-potion").put("name", "Potion de soin");
        assertResult(attack(attacker, target, attackerPlayer), expected);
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

    @ParameterizedTest
    @CsvSource({"1, 5, CRITICAL_MISS", "7, 11, MISS"})
    void aMissReturns200AndLeavesTheTargetsHealthIntact(int roll, int total, String outcome) throws Exception {
        rolls.add(new DieRoll(20, roll));

        assertResult(attack(attacker, target, attackerPlayer), expectedAttack(roll, total, outcome, 0, 12));
        assertEquals(12, hitPointsInGame(target));
    }

    @Test
    void anEliminationWithAFullInventoryReportsExperienceAndANullItem() throws Exception {
        for (int i = 0; i < 9; i++) {
            attacker.addToInventory("dagger");
        }
        game.damage(target.getHeroId(), 10);
        rolls.addAll(List.of(new DieRoll(20, 8), new DieRoll(4, 1)));

        ObjectNode expected = expectedAttack(8, 12, "HIT", 3, 0)
                .put("targetDefeated", true)
                .put("experienceGained", 300)
                .put("gameState", "FINISHED");
        assertResult(attack(attacker, target, attackerPlayer), expected);
    }

    @Test
    void anUnarmedAttackReturns200AndAppliesTheDamageInTheGame() throws Exception {
        rolls.addAll(List.of(new DieRoll(20, 10), new DieRoll(4, 3)));
        ObjectNode expected = expectedAttack(10, 12, "HIT", 3, 9)
                .put("attackerId", target.getHeroId().toString())
                .put("targetId", attacker.getHeroId().toString());

        assertResult(attack(target, attacker, targetPlayer), expected);
        assertEquals(9, hitPointsInGame(attacker));
    }

    @Test
    void unequippingDuringTheGameChangesTheNextAttackAndDefense() throws Exception {
        target.addToInventory("chain-mail");
        target.equipArmor(new InMemoryEquipmentCatalog().findById("chain-mail").orElseThrow());
        assertEquals(16, target.getArmorClass());

        HttpResponse<String> weapon = unequip(attacker, "weapon", attackerPlayer);
        assertEquals(200, weapon.statusCode(), weapon.body());
        HttpResponse<String> armor = unequip(target, "armor", targetPlayer);
        assertEquals(200, armor.statusCode(), armor.body());

        rolls.addAll(List.of(new DieRoll(20, 10), new DieRoll(4, 3)));
        assertResult(attack(attacker, target, attackerPlayer), expectedAttack(10, 12, "HIT", 3, 9));
    }

    @Test
    void anEliminatedHeroCannotUnequipUntilTheGameEnds() throws Exception {
        Game nextGame = startThreePlayerGame();
        nextGame.damage(attacker.getHeroId(), 12);

        assertError(unequip(attacker, "weapon", attackerPlayer), 409, "HERO_OUT_OF_COMBAT");
        assertEquals("dagger", attacker.getWeaponId().orElseThrow());

        nextGame.damage(target.getHeroId(), 12);
        assertEquals(200, unequip(attacker, "weapon", attackerPlayer).statusCode());
    }

    @Test
    void anUnknownAttackerOrTargetReturns404() throws Exception {
        UUID unknown = UUID.randomUUID();

        assertError(post(unknown.toString(), body(target.getHeroId()), attackerPlayer), 404, "HERO_NOT_FOUND");
        assertError(post(attacker.getHeroId().toString(), body(unknown), attackerPlayer), 404, "TARGET_NOT_FOUND");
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
    void anInvalidAttackerIdReturns400() throws Exception {
        assertError(post("not-a-uuid", body(target.getHeroId()), attackerPlayer), 400, "INVALID_REQUEST");
        assertEquals(12, hitPointsInGame(attacker));
    }

    @Test
    void anAttackOnTheSameHeroReturns422() throws Exception {
        assertError(attack(attacker, attacker, attackerPlayer), 422, "INVALID_TARGET");
        assertEquals(12, hitPointsInGame(attacker));
    }

    @Test
    void anAttackOnAHeroOutsideTheGameReturns409() throws Exception {
        Hero other = createHero(UUID.randomUUID(), "Galen");

        assertError(attack(attacker, other, attackerPlayer), 409, "TARGET_NOT_IN_SAME_GAME");
        assertEquals(12, hitPointsInGame(target));
    }

    @Test
    void ownershipIsCheckedBeforeGameMembership() throws Exception {
        UUID owner = UUID.randomUUID();
        Hero outsideGame = createHero(owner, "Galen");

        assertError(attack(outsideGame, target, attackerPlayer), 403, "FORBIDDEN");
        assertError(attack(outsideGame, target, owner), 409, "HERO_NOT_IN_GAME");
    }

    @Test
    void anEliminatedHeroReturnsDifferentErrorsAsAttackerAndTarget() throws Exception {
        Game nextGame = startThreePlayerGame();
        nextGame.damage(target.getHeroId(), 12);

        assertError(attack(attacker, target, attackerPlayer), 409, "TARGET_OUT_OF_COMBAT");
        assertError(attack(target, attacker, targetPlayer), 409, "HERO_OUT_OF_COMBAT");
    }

    @Test
    void onlyTheAuthenticatedPlayerOfTheAttackingHeroCanAttack() throws Exception {
        assertError(attack(attacker, target, null), 401, "NOT_AUTHENTICATED");
        assertError(attack(attacker, target, targetPlayer), 403, "FORBIDDEN");
        assertEquals(12, hitPointsInGame(target));
    }

    private Game startThreePlayerGame() {
        game.damage(target.getHeroId(), 12);
        Hero third = createHero(UUID.randomUUID(), "Cara");
        Game nextGame = new Game(games.nextId(), UUID.randomUUID(),
                List.of(participant(attacker), participant(target), participant(third)));
        games.create(nextGame);
        return nextGame;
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

    private HttpResponse<String> unequip(Hero hero, String slot, UUID player) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(baseUri.resolve("heroes/" + hero.getHeroId() + "/" + slot))
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", "Bearer " + player)
                .DELETE().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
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

    private ObjectNode expectedAttack(int roll, int attackTotal, String outcome, int damage, int currentHitPoints) {
        ObjectNode expected = JSON.createObjectNode()
                .put("attackerId", attacker.getHeroId().toString())
                .put("targetId", target.getHeroId().toString())
                .put("roll", roll)
                .put("attackTotal", attackTotal)
                .put("targetArmorClass", 12)
                .put("outcome", outcome)
                .put("damage", damage)
                .put("targetDefeated", false)
                .put("experienceGained", 0)
                .putNull("itemGained")
                .put("gameState", "IN_PROGRESS");
        expected.putObject("targetHitPoints").put("current", currentHitPoints).put("max", 12);
        return expected;
    }

    private static void assertResult(HttpResponse<String> response, JsonNode expected) throws Exception {
        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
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

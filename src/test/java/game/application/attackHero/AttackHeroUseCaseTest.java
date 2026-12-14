package game.application.attackHero;

import game.application.attackHero.AttackHeroUseCase.HeroNotFoundException;
import game.application.attackHero.AttackHeroUseCase.Output;
import game.application.checkElimination.CheckHeroEliminationUseCase;
import game.domain.Game;
import game.domain.Participant;
import game.domain.exception.InvalidAttackException;
import game.domain.exception.InvalidAttackException.Reason;
import game.infrastructure.HeroModuleCombatStatsProvider;
import game.infrastructure.HeroModuleRewardWriter;
import game.infrastructure.InMemoryGameRepository;
import hero.application.getHero.GetHeroCombatStatsUseCase;
import hero.application.rewardHero.RewardHeroUseCase;
import hero.domain.Characteristic;
import hero.domain.Hero;
import hero.domain.HeroClass;
import hero.domain.HeroFactory;
import hero.domain.HeroName;
import hero.domain.Species;
import hero.infrastructure.InMemoryEquipmentCatalog;
import hero.infrastructure.InMemoryHeroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttackHeroUseCaseTest {

    private final InMemoryHeroRepository heroes = new InMemoryHeroRepository();
    private final InMemoryGameRepository games = new InMemoryGameRepository();
    private final InMemoryEquipmentCatalog equipment = new InMemoryEquipmentCatalog();
    private final UUID attackerOwner = UUID.randomUUID();
    private final UUID targetOwner = UUID.randomUUID();

    private Hero attacker;
    private Hero target;
    private Hero thirdHero;
    private Game game;

    @BeforeEach
    void setUp() {
        attacker = createHero(attackerOwner, "Aria");
        target = createHero(targetOwner, "Bram");
        attacker.addToInventory("dagger");
        attacker.equipWeapon(equipment.findById("dagger").orElseThrow());
        thirdHero = createHero(UUID.randomUUID(), "Cara");
        game = createGame(attacker, target, thirdHero);
    }

    @Test
    void consecutiveAttacksUpdateOnlyTheTargetsRemainingHealthInTheGame() {
        AttackHeroUseCase useCase = useCase(new DieRoll(20, 8), new DieRoll(4, 2),
                new DieRoll(20, 8), new DieRoll(4, 3));

        assertEquals(new Output(true, false, 4, 8, "IN_PROGRESS"), attackWith(useCase));
        assertEquals(8, hitPoints(game, target));
        assertEquals(new Output(true, false, 5, 3, "IN_PROGRESS"), attackWith(useCase));
        assertEquals(3, hitPoints(games.findById(game.getId()).orElseThrow(), target));
        assertEquals(0, attacker.getProgression().getExperience());
        assertEquals(List.of("dagger"), attacker.getInventory());
        assertEquals(12, target.getHealthPoints().getCurrent());
        assertEquals(12, hitPoints(game, attacker));
    }

    @Test
    void aMissLeavesTheTargetsHealthIntact() {
        assertEquals(new Output(false, false, 0, 12, "IN_PROGRESS"), attackWith(useCase(new DieRoll(20, 7))));
        assertEquals(12, hitPoints(game, target));
    }

    @Test
    void aHeroWithoutAnEquippedWeaponCannotAttack() {
        target.addToInventory("dagger");

        assertRefusal(Reason.NO_WEAPON,
                () -> useCase().execute(target.getHeroId(), attacker.getHeroId(), targetOwner));

        assertEquals(12, hitPoints(game, attacker));
        assertEquals(12, hitPoints(game, target));
    }

    @Test
    void anUnknownAttackerOrTargetIsRefused() {
        UUID unknown = UUID.randomUUID();
        AttackHeroUseCase useCase = useCase();

        assertThrows(HeroNotFoundException.class, () -> useCase.execute(unknown, target.getHeroId(), attackerOwner));
        assertThrows(HeroNotFoundException.class, () -> useCase.execute(attacker.getHeroId(), unknown, attackerOwner));
        assertEquals(12, hitPoints(game, target));
    }

    @Test
    void aHeroCannotAttackThemselves() {
        assertRefusal(Reason.SAME_HERO,
                () -> useCase().execute(attacker.getHeroId(), attacker.getHeroId(), attackerOwner));
        assertEquals(12, hitPoints(game, attacker));
    }

    @Test
    void heroesInSeparateGamesCannotAttackEachOther() {
        Hero otherTarget = createHero(UUID.randomUUID(), "Galen");
        Hero otherPlayer = createHero(UUID.randomUUID(), "Dara");
        Game anotherGame = createGame(otherTarget, otherPlayer);

        assertRefusal(Reason.DIFFERENT_GAMES,
                () -> useCase().execute(attacker.getHeroId(), otherTarget.getHeroId(), attackerOwner));

        assertEquals(12, hitPoints(game, attacker));
        assertEquals(12, hitPoints(anotherGame, otherTarget));
    }

    @Test
    void anotherPlayerCannotAttackWithTheHero() {
        assertRefusal(Reason.ATTACKER_NOT_OWNED,
                () -> useCase().execute(attacker.getHeroId(), target.getHeroId(), targetOwner));
        assertEquals(12, hitPoints(game, target));
    }

    @Test
    void ambiguityBetweenTwoSharedGamesPreservesHealthInBothGames() {
        Game anotherGame = createGame(attacker, target);

        assertRefusal(Reason.AMBIGUOUS_GAME, () -> attackWith(useCase()));

        assertEquals(12, hitPoints(game, target));
        assertEquals(12, hitPoints(anotherGame, target));
    }

    @Test
    void anEliminatedHeroCannotBeTargetedOrAttackWhileTwoOthersAreStanding() {
        AttackHeroUseCase useCase = useCase(new DieRoll(20, 8), new DieRoll(4, 4),
                new DieRoll(20, 20), new DieRoll(4, 4), new DieRoll(4, 4));

        assertEquals(new Output(true, false, 6, 6, "IN_PROGRESS"), attackWith(useCase));
        assertEquals(new Output(true, true, 10, 0, "IN_PROGRESS"), attackWith(useCase));
        assertTrue(game.getWinnerHeroId().isEmpty());
        assertTrue(new CheckHeroEliminationUseCase(games).isEliminatedFromOngoingGame(target.getHeroId()));
        assertRefusal(Reason.HERO_ELIMINATED, () -> attackWith(useCase));
        assertRefusal(Reason.HERO_ELIMINATED,
                () -> useCase.execute(target.getHeroId(), attacker.getHeroId(), targetOwner));
        assertEquals(0, hitPoints(game, target));
        assertEquals(300, attacker.getProgression().getExperience());
        assertEquals(List.of("dagger", "healing-potion"), attacker.getInventory());
        assertEquals(18, hitPoints(game, attacker));
        assertEquals(12, target.getHealthPoints().getCurrent());
    }

    @Test
    void levelingUpPreservesDamageAndTheNextEliminationRewardsTheWinnerAgain() {
        game.damage(attacker.getHeroId(), 4);
        game.damage(target.getHeroId(), 10);
        game.damage(thirdHero.getHeroId(), 10);
        AttackHeroUseCase useCase = useCase(new DieRoll(20, 8), new DieRoll(4, 1),
                new DieRoll(20, 8), new DieRoll(4, 1));

        attackWith(useCase);

        assertEquals(2, attacker.getProgression().getLevel());
        assertEquals(300, attacker.getProgression().getExperience());
        assertEquals(18, attacker.getHealthPoints().getMaximum());
        Participant leveledUp = game.findParticipant(attacker.getHeroId()).orElseThrow();
        assertEquals(18, leveledUp.getMaxHitPoints());
        assertEquals(14, leveledUp.getCurrentHitPoints());

        Output lastAttack = useCase.execute(attacker.getHeroId(), thirdHero.getHeroId(), attackerOwner);

        assertEquals("FINISHED", lastAttack.gameState());
        assertEquals(600, attacker.getProgression().getExperience());
        assertEquals(18, hitPoints(game, attacker));
        assertEquals(List.of("dagger", "healing-potion", "healing-potion"), attacker.getInventory());
    }

    @Test
    void theRewardCanBeUsedAsAHealingPotion() {
        game.damage(target.getHeroId(), 10);
        attackWith(useCase(new DieRoll(20, 8), new DieRoll(4, 1)));

        attacker.takeDamage(6);
        int healed = attacker.useItem(equipment.findById("healing-potion").orElseThrow(), sides -> 2);

        assertEquals(6, healed);
        assertEquals(List.of("dagger"), attacker.getInventory());
    }

    @Test
    void aFullInventoryOnlyPreventsThePotionReward() {
        for (int i = 0; i < 9; i++) {
            attacker.addItemToInventory("Objet " + i);
        }
        List<String> inventory = attacker.getInventory();
        game.damage(target.getHeroId(), 10);

        attackWith(useCase(new DieRoll(20, 8), new DieRoll(4, 1)));

        assertEquals(inventory, attacker.getInventory());
        assertEquals(300, attacker.getProgression().getExperience());
        assertEquals(18, hitPoints(game, attacker));
        assertTrue(game.isEliminated(target.getHeroId()));
    }

    @Test
    void concurrentLethalAttacksRewardTheEliminationOnlyOnce() throws Exception {
        game.damage(target.getHeroId(), 10);
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<Boolean> attempt = () -> {
            AttackHeroUseCase useCase = useCase(new DieRoll(20, 8), new DieRoll(4, 1));
            start.await(5, TimeUnit.SECONDS);
            try {
                attackWith(useCase);
                return true;
            } catch (InvalidAttackException refused) {
                assertEquals(Reason.HERO_ELIMINATED, refused.getReason());
                return false;
            }
        };

        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(attempt);
            var second = executor.submit(attempt);
            assertNotEquals(first.get(), second.get());
        }
        assertEquals(300, attacker.getProgression().getExperience());
        assertEquals(List.of("dagger", "healing-potion"), attacker.getInventory());
    }

    private Output attackWith(AttackHeroUseCase useCase) {
        return useCase.execute(attacker.getHeroId(), target.getHeroId(), attackerOwner);
    }

    private AttackHeroUseCase useCase(DieRoll... rolls) {
        var results = List.of(rolls).iterator();
        var stats = new HeroModuleCombatStatsProvider(new GetHeroCombatStatsUseCase(heroes));
        var rewards = new HeroModuleRewardWriter(new RewardHeroUseCase(heroes));
        return new AttackHeroUseCase(games, stats, rewards, sides -> {
            assertTrue(results.hasNext(), "Un dé a été lancé alors qu'aucun jet n'était prévu.");
            DieRoll next = results.next();
            assertEquals(next.sides(), sides);
            return next.value();
        });
    }

    private Hero createHero(UUID owner, String name) {
        var values = new EnumMap<Characteristic, Integer>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            values.put(characteristic, 10);
        }
        values.put(Characteristic.STRENGTH, 15);
        values.put(Characteristic.DEXTERITY, 13);
        Hero hero = HeroFactory.createHeroLevel1(owner, new HeroName(name), Species.HUMAN, HeroClass.WARRIOR, values);
        heroes.create(hero);
        return hero;
    }

    private Game createGame(Hero... heroesInGame) {
        List<Participant> participants = Arrays.stream(heroesInGame).map(AttackHeroUseCaseTest::participant).toList();
        Game created = new Game(games.nextId(), UUID.randomUUID(), participants);
        games.create(created);
        return created;
    }

    private static Participant participant(Hero hero) {
        return Participant.withFullHealth(hero.getOwnerId().orElseThrow(), hero.getHeroId(), hero.getName().getValue(),
                hero.getHealthPoints().getMaximum());
    }

    private static int hitPoints(Game game, Hero hero) {
        return game.findParticipant(hero.getHeroId()).orElseThrow().getCurrentHitPoints();
    }

    private static void assertRefusal(Reason reason, Runnable attack) {
        assertEquals(reason, assertThrows(InvalidAttackException.class, attack::run).getReason());
    }

    private record DieRoll(int sides, int value) {
    }
}

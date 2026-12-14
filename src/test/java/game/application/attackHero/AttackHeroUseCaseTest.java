package game.application.attackHero;

import game.application.attackHero.AttackHeroUseCase.HeroNotFoundException;
import game.application.attackHero.AttackHeroUseCase.Output;
import game.application.checkElimination.CheckHeroEliminationUseCase;
import game.domain.Game;
import game.domain.Participant;
import game.domain.exception.InvalidAttackException;
import game.domain.exception.InvalidAttackException.Reason;
import game.infrastructure.HeroModuleCombatStatsProvider;
import game.infrastructure.InMemoryGameRepository;
import hero.application.getHero.GetHeroCombatStatsUseCase;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    private Game game;

    @BeforeEach
    void setUp() {
        attacker = createHero(attackerOwner, "Aria");
        target = createHero(targetOwner, "Bram");
        attacker.addToInventory("dagger");
        attacker.equipWeapon(equipment.findById("dagger").orElseThrow());
        game = createGame(attacker, target, createHero(UUID.randomUUID(), "Cara"));
    }

    @Test
    void consecutiveAttacksUpdateOnlyTheTargetsRemainingHealthInTheGame() {
        AttackHeroUseCase useCase = useCase(new DieRoll(20, 8), new DieRoll(4, 2),
                new DieRoll(20, 8), new DieRoll(4, 3));

        assertEquals(new Output(true, false, 4, 8, "IN_PROGRESS"), attackWith(useCase));
        assertEquals(8, hitPoints(game, target));
        assertEquals(new Output(true, false, 5, 3, "IN_PROGRESS"), attackWith(useCase));
        assertEquals(3, hitPoints(games.findById(game.getId()).orElseThrow(), target));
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
        assertEquals(12, hitPoints(game, attacker));
        assertEquals(12, target.getHealthPoints().getCurrent());
    }

    private Output attackWith(AttackHeroUseCase useCase) {
        return useCase.execute(attacker.getHeroId(), target.getHeroId(), attackerOwner);
    }

    private AttackHeroUseCase useCase(DieRoll... rolls) {
        var results = List.of(rolls).iterator();
        var stats = new HeroModuleCombatStatsProvider(new GetHeroCombatStatsUseCase(heroes));
        return new AttackHeroUseCase(games, stats, sides -> {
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

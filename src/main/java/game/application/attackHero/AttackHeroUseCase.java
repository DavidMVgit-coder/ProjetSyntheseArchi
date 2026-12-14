package game.application.attackHero;

import game.application.port.GameRepository;
import game.application.port.HeroCombatStatsProvider;
import game.application.port.HeroCombatStatsProvider.CombatStats;
import game.application.port.HeroRewardWriter;
import game.domain.Game;
import game.domain.Participant;
import game.domain.WeaponAttack;
import game.domain.exception.InvalidAttackException;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntUnaryOperator;

public final class AttackHeroUseCase {

    private final GameRepository gameRepository;
    private final HeroCombatStatsProvider heroes;
    private final HeroRewardWriter rewards;
    private final IntUnaryOperator dice;

    public AttackHeroUseCase(GameRepository gameRepository, HeroCombatStatsProvider heroes,
                             HeroRewardWriter rewards, IntUnaryOperator dice) {
        this.gameRepository = Objects.requireNonNull(gameRepository);
        this.heroes = Objects.requireNonNull(heroes);
        this.rewards = Objects.requireNonNull(rewards);
        this.dice = Objects.requireNonNull(dice);
    }

    public Output execute(UUID attackerId, UUID targetId, UUID authenticatedPlayerId) {
        CombatStats attacker = heroes.findById(attackerId).orElseThrow(() -> new HeroNotFoundException(attackerId));
        if (attacker.ownerId().filter(authenticatedPlayerId::equals).isEmpty()) {
            throw new InvalidAttackException(InvalidAttackException.Reason.ATTACKER_NOT_OWNED);
        }
        CombatStats target = heroes.findById(targetId).orElseThrow(() -> new TargetNotFoundException(targetId));
        Game game = findSharedGame(attackerId, targetId);
        Game.AttackResult result = game.attack(attackerId, targetId, authenticatedPlayerId,
                () -> weaponOrFists(attacker).roll(dice, attacker.strengthModifier(), attacker.dexterityModifier(),
                        target.armorClass()),
                () -> rewards.rewardElimination(attackerId));
        return Output.from(attackerId, result);
    }

    private Game findSharedGame(UUID attackerId, UUID targetId) {
        List<Game> activeGames = gameRepository.findByHeroId(attackerId).stream()
                .filter(Game::isInProgress)
                .toList();
        if (activeGames.isEmpty()) {
            throw new InvalidAttackException(InvalidAttackException.Reason.HERO_NOT_IN_GAME);
        }
        List<Game> sharedGames = activeGames.stream()
                .filter(game -> game.findParticipant(targetId).isPresent())
                .toList();
        if (sharedGames.isEmpty()) {
            throw new InvalidAttackException(InvalidAttackException.Reason.DIFFERENT_GAMES);
        }
        if (sharedGames.size() > 1) {
            throw new InvalidAttackException(InvalidAttackException.Reason.AMBIGUOUS_GAME);
        }
        return sharedGames.getFirst();
    }

    private WeaponAttack weaponOrFists(CombatStats attacker) {
        return attacker.weaponId()
                .map(id -> WeaponAttack.findById(id)
                        .orElseThrow(() -> new InvalidAttackException(InvalidAttackException.Reason.UNKNOWN_WEAPON)))
                .orElse(WeaponAttack.FISTS);
    }

    public record Output(UUID attackerId, UUID targetId, int roll, int attackTotal, int targetArmorClass,
                         String outcome, int damage, int targetCurrentHitPoints, int targetMaxHitPoints,
                         boolean targetDefeated, int experienceGained, Optional<Item> itemGained, String gameState) {

        private static Output from(UUID attackerId, Game.AttackResult result) {
            WeaponAttack.Roll roll = result.roll();
            Participant target = result.target();
            return new Output(attackerId, target.getHeroId(), roll.naturalRoll(), roll.attackTotal(),
                    roll.targetArmorClass(), roll.outcome().name(), roll.damage(), target.getCurrentHitPoints(),
                    target.getMaxHitPoints(), target.isEliminated(), result.reward().experienceGained(),
                    result.reward().itemGained().map(item -> new Item(item.id(), item.name())),
                    result.gameState().name());
        }

        public record Item(String id, String name) {
        }
    }

    public static final class HeroNotFoundException extends RuntimeException {
        public HeroNotFoundException(UUID heroId) {
            super("Le héros '" + heroId + "' est introuvable.");
        }
    }

    public static final class TargetNotFoundException extends RuntimeException {
        public TargetNotFoundException(UUID targetId) {
            super("La cible '" + targetId + "' est introuvable.");
        }
    }
}

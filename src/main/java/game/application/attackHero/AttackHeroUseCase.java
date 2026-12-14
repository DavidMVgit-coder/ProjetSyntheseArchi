package game.application.attackHero;

import game.application.port.GameRepository;
import game.application.port.HeroCombatStatsProvider;
import game.application.port.HeroCombatStatsProvider.CombatStats;
import game.application.port.HeroRewardWriter;
import game.domain.Game;
import game.domain.WeaponAttack;
import game.domain.exception.InvalidAttackException;

import java.util.List;
import java.util.Objects;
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
        CombatStats attacker = requireHero(attackerId);
        CombatStats target = requireHero(targetId);
        Game game = findSharedGame(attackerId, targetId);
        Game.AttackResult result = game.attack(attackerId, targetId, authenticatedPlayerId,
                () -> equippedWeapon(attacker).roll(dice, attacker.strengthModifier(), attacker.dexterityModifier(),
                        target.armorClass()),
                () -> rewards.rewardElimination(attackerId));
        return new Output(result.hit(), result.critical(), result.damage(), result.targetCurrentHitPoints(),
                result.gameState().name());
    }

    private CombatStats requireHero(UUID heroId) {
        return heroes.findById(heroId).orElseThrow(() -> new HeroNotFoundException(heroId));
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

    private WeaponAttack equippedWeapon(CombatStats attacker) {
        String weaponId = attacker.weaponId()
                .orElseThrow(() -> new InvalidAttackException(InvalidAttackException.Reason.NO_WEAPON));
        return WeaponAttack.findById(weaponId)
                .orElseThrow(() -> new InvalidAttackException(InvalidAttackException.Reason.UNKNOWN_WEAPON));
    }

    public record Output(boolean hit, boolean critical, int damage, int targetCurrentHitPoints, String gameState) {
    }

    public static final class HeroNotFoundException extends RuntimeException {
        public HeroNotFoundException(UUID heroId) {
            super("Le héros '" + heroId + "' est introuvable.");
        }
    }
}

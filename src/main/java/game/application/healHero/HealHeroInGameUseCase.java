package game.application.healHero;

import game.application.port.GameRepository;
import game.domain.Game;
import game.domain.Participant;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class HealHeroInGameUseCase {

    private final GameRepository repository;

    public HealHeroInGameUseCase(GameRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public Optional<Output> execute(UUID heroId, int healing) {
        Objects.requireNonNull(heroId, "L'identifiant du héros est obligatoire.");

        return repository.findByHeroId(heroId).stream()
                .filter(Game::isInProgress)
                .findFirst()
                .map(game -> {
                    int healed = game.heal(heroId, healing);
                    Participant hero = game.findParticipant(heroId).orElseThrow();
                    return new Output(healed, hero.getCurrentHitPoints(), hero.getMaxHitPoints());
                });
    }

    public record Output(int healed, int currentHitPoints, int maxHitPoints) {
    }
}

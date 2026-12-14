package game.application.checkHeroInGame;

import game.application.port.GameRepository;
import game.domain.Game;

import java.util.Objects;
import java.util.UUID;

public class CheckHeroInGameUseCase {

    private final GameRepository repository;

    public CheckHeroInGameUseCase(GameRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public boolean isInGameInProgress(UUID heroId) {
        Objects.requireNonNull(heroId, "L'identifiant du héros est obligatoire.");
        return repository.findByHeroId(heroId).stream().anyMatch(Game::isInProgress);
    }
}

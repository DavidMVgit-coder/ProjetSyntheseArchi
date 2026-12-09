package game.application.checkElimination;

import game.application.port.GameRepository;

import java.util.Objects;
import java.util.UUID;

public class CheckHeroEliminationUseCase {

    private final GameRepository repository;

    public CheckHeroEliminationUseCase(GameRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public boolean isEliminatedFromOngoingGame(UUID heroId) {
        Objects.requireNonNull(heroId, "L'identifiant du héros est obligatoire.");

        return repository.findByHeroId(heroId).stream()
                .anyMatch(game -> game.isEliminated(heroId));
    }
}

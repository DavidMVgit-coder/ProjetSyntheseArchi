package game.application.getGame;

import game.application.GameOutput;
import game.application.GameOutputMapper;
import game.application.port.GameRepository;
import game.application.port.HeroStatsProvider;
import game.domain.Game;
import game.domain.GameId;
import game.domain.exception.InvalidGameException;

import java.util.Objects;
import java.util.UUID;

public class GetGameUseCase {

    private final GameRepository repository;
    private final HeroStatsProvider heroStatsProvider;

    public GetGameUseCase(GameRepository repository, HeroStatsProvider heroStatsProvider) {
        this.repository = Objects.requireNonNull(repository);
        this.heroStatsProvider = Objects.requireNonNull(heroStatsProvider);
    }

    public GameOutput execute(String gameId, UUID authenticatedPlayerId) {
        Game game = findGame(gameId);

        if (!game.isPlayedBy(authenticatedPlayerId)) {
            throw new GameAccessDeniedException();
        }

        return GameOutputMapper.toOutput(game, heroStatsProvider);
    }

    private Game findGame(String gameId) {
        try {
            return repository.findById(new GameId(gameId))
                    .orElseThrow(() -> new GameNotFoundException(gameId));
        } catch (InvalidGameException invalidId) {
            throw new GameNotFoundException(gameId);
        }
    }
}

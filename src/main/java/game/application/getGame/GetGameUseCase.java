package game.application.getGame;

import game.application.port.GameRepository;
import game.application.port.HeroStatsProvider;
import game.domain.Game;
import game.domain.GameId;
import game.domain.Participant;
import game.domain.exception.InvalidGameException;

import java.util.Objects;
import java.util.UUID;

public class GetGameUseCase {

    private static final String MODE = "FREE_FOR_ALL";

    private final GameRepository repository;
    private final HeroStatsProvider heroStatsProvider;

    public GetGameUseCase(GameRepository repository, HeroStatsProvider heroStatsProvider) {
        this.repository = Objects.requireNonNull(repository);
        this.heroStatsProvider = Objects.requireNonNull(heroStatsProvider);
    }

    public GameDetails execute(String gameId, UUID authenticatedPlayerId) {
        Game game = findGame(gameId);

        if (!game.isPlayedBy(authenticatedPlayerId)) {
            throw new GameAccessDeniedException();
        }

        return new GameDetails(
                game.getId().value(),
                game.getLobbyId(),
                MODE,
                game.getStatus().name(),
                null,
                game.getParticipants().stream().map(this::toHeroInGame).toList());
    }

    private Game findGame(String gameId) {
        try {
            return repository.findById(new GameId(gameId))
                    .orElseThrow(() -> new GameNotFoundException(gameId));
        } catch (InvalidGameException invalidId) {
            throw new GameNotFoundException(gameId);
        }
    }

    private GameDetails.HeroInGame toHeroInGame(Participant participant) {
        int level = heroStatsProvider.findById(participant.getHeroId())
                .map(hero -> hero.level())
                .orElse(1);
        return new GameDetails.HeroInGame(
                participant.getHeroId(),
                participant.getHeroName(),
                participant.getPlayerId(),
                level,
                participant.getCurrentHitPoints(),
                participant.getMaxHitPoints());
    }
}

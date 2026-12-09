package game.application.port;

import game.domain.Game;
import game.domain.GameId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GameRepository {

    GameId nextId();

    void create(Game game);

    Optional<Game> findById(GameId id);

    List<Game> findByHeroId(UUID heroId);
}

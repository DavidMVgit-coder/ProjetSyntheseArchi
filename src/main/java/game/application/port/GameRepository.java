package game.application.port;

import game.domain.Game;
import game.domain.GameId;

import java.util.Optional;

public interface GameRepository {

    GameId nextId();

    void create(Game game);

    Optional<Game> findById(GameId id);
}

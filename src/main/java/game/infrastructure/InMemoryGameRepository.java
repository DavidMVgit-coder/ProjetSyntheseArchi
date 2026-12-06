package game.infrastructure;

import game.application.port.GameRepository;
import game.domain.Game;
import game.domain.GameId;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryGameRepository implements GameRepository {

    private final AtomicLong sequence = new AtomicLong();
    private final Map<GameId, Game> games = new HashMap<>();

    @Override
    public GameId nextId() {
        return GameId.fromSequence(sequence.incrementAndGet());
    }

    @Override
    public synchronized void create(Game game) {
        if (games.containsKey(game.getId())) {
            throw new IllegalStateException("La partie '" + game.getId() + "' existe déjà.");
        }
        games.put(game.getId(), game);
    }

    @Override
    public synchronized Optional<Game> findById(GameId id) {
        return Optional.ofNullable(games.get(id));
    }
}

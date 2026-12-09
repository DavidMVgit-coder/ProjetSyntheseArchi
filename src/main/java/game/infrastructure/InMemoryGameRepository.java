package game.infrastructure;

import game.application.port.GameRepository;
import game.domain.Game;
import game.domain.GameId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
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

    @Override
    public synchronized List<Game> findByHeroId(UUID heroId) {
        return games.values().stream()
                .filter(game -> game.getParticipants().stream()
                        .anyMatch(participant -> participant.getHeroId().equals(heroId)))
                .toList();
    }
}

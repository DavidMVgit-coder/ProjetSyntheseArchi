package game.infrastructure;

import game.domain.Game;
import game.domain.GameId;
import game.domain.Participant;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryGameRepositoryTest {

    @Test
    void generatesSequentialIdentifiersStartingAtGOne() {
        InMemoryGameRepository repository = new InMemoryGameRepository();

        assertEquals(new GameId("g-1"), repository.nextId());
        assertEquals(new GameId("g-2"), repository.nextId());
    }

    @Test
    void neverGeneratesTheSameIdentifierTwiceUnderConcurrency() {
        InMemoryGameRepository repository = new InMemoryGameRepository();
        Set<GameId> ids = ConcurrentHashMap.newKeySet();

        IntStream.range(0, 1000).parallel().forEach(i -> ids.add(repository.nextId()));

        assertEquals(1000, ids.size());
    }

    @Test
    void findsACreatedGame() {
        InMemoryGameRepository repository = new InMemoryGameRepository();
        Game game = game(repository.nextId());

        repository.create(game);

        assertSame(game, repository.findById(game.getId()).orElseThrow());
        assertTrue(repository.findById(new GameId("g-99")).isEmpty());
    }

    @Test
    void refusesToCreateTheSameGameTwice() {
        InMemoryGameRepository repository = new InMemoryGameRepository();
        Game game = game(repository.nextId());
        repository.create(game);

        assertThrows(IllegalStateException.class, () -> repository.create(game));
    }

    @Test
    void findsTheGamesOfAHero() {
        InMemoryGameRepository repository = new InMemoryGameRepository();
        Game game = game(repository.nextId());
        repository.create(game);
        repository.create(game(repository.nextId()));
        UUID heroId = game.getParticipants().get(0).getHeroId();

        assertEquals(List.of(game), repository.findByHeroId(heroId));
        assertTrue(repository.findByHeroId(UUID.randomUUID()).isEmpty());
    }

    private static Game game(GameId id) {
        return new Game(id, UUID.randomUUID(), List.of(
                Participant.withFullHealth(UUID.randomUUID(), UUID.randomUUID(), "Aria", 11),
                Participant.withFullHealth(UUID.randomUUID(), UUID.randomUUID(), "Bram", 12)));
    }
}

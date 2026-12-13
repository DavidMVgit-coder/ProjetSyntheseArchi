package game.application.getGame;

import game.application.port.HeroStats;
import game.domain.Game;
import game.domain.GameId;
import game.domain.Participant;
import game.infrastructure.InMemoryGameRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GetGameUseCaseTest {

    private final UUID aria = UUID.randomUUID();
    private final UUID bram = UUID.randomUUID();
    private final UUID thorin = UUID.randomUUID();
    private final UUID eldrin = UUID.randomUUID();

    private GetGameUseCase useCase;

    @BeforeEach
    void setUp() {
        InMemoryGameRepository repository = new InMemoryGameRepository();
        repository.create(new Game(new GameId("g-1"), UUID.randomUUID(), List.of(
                Participant.withFullHealth(aria, thorin, "Thorin", 12),
                Participant.withFullHealth(bram, eldrin, "Eldrin", 10))));

        useCase = new GetGameUseCase(repository,
                heroId -> Optional.of(new HeroStats("peu importe", heroId.equals(thorin) ? 2 : 1, 0)));
    }

    @Test
    void aPlayerOfTheGameSeesItsStateAndItsHeroes() {
        GameDetails game = useCase.execute("g-1", aria);

        assertEquals("g-1", game.id());
        assertEquals("FREE_FOR_ALL", game.mode());
        assertEquals("IN_PROGRESS", game.state());
        assertNull(game.winnerHeroId());
        assertEquals(new GameDetails.HeroInGame(thorin, "Thorin", aria, 2, 12, 12), game.heroes().get(0));
        assertEquals(new GameDetails.HeroInGame(eldrin, "Eldrin", bram, 1, 10, 10), game.heroes().get(1));
    }

    @Test
    void aPlayerWithoutAHeroInTheGameIsRefused() {
        assertThrows(GameAccessDeniedException.class, () -> useCase.execute("g-1", UUID.randomUUID()));
    }

    @Test
    void anUnknownGameIsRefused() {
        assertThrows(GameNotFoundException.class, () -> useCase.execute("g-99", aria));
    }

    @Test
    void aMalformedGameIdIsAnUnknownGame() {
        assertThrows(GameNotFoundException.class, () -> useCase.execute("abc", aria));
    }
}

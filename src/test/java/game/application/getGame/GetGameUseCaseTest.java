package game.application.getGame;

import game.application.GameOutput;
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
    private Game game;
    private GetGameUseCase useCase;

    @BeforeEach
    void setUp() {
        InMemoryGameRepository repository = new InMemoryGameRepository();
        game = new Game(new GameId("g-1"), UUID.randomUUID(), List.of(
                Participant.withFullHealth(aria, thorin, "Thorin", 12),
                Participant.withFullHealth(bram, eldrin, "Eldrin", 10)));
        repository.create(game);
        useCase = new GetGameUseCase(repository,
                heroId -> Optional.of(new HeroStats("peu importe", heroId.equals(thorin) ? 2 : 1, 0)));
    }

    @Test
    void aPlayerOfTheGameSeesItsStateAndItsHeroes() {
        GameOutput output = useCase.execute("g-1", aria);

        assertEquals("g-1", output.id());
        assertEquals("FREE_FOR_ALL", output.mode());
        assertEquals("IN_PROGRESS", output.state());
        assertNull(output.winnerHeroId());
        assertEquals(new GameOutput.HeroInGame(thorin, "Thorin", aria, 2, 12, 12), output.heroes().get(0));
        assertEquals(new GameOutput.HeroInGame(eldrin, "Eldrin", bram, 1, 10, 10), output.heroes().get(1));
    }

    @Test
    void aWoundedHeroShowsItsCurrentHitPointsDuringTheGame() {
        game.damage(eldrin, 4);

        GameOutput output = useCase.execute("g-1", bram);

        assertEquals("IN_PROGRESS", output.state());
        assertEquals(new GameOutput.HeroInGame(eldrin, "Eldrin", bram, 1, 6, 10), output.heroes().get(1));
    }

    @Test
    void aFinishedGameShowsItsWinnerAndEveryHeroBackAtFullHealth() {
        game.damage(thorin, 5);
        game.damage(eldrin, 10);

        GameOutput output = useCase.execute("g-1", bram);

        assertEquals("FINISHED", output.state());
        assertEquals(thorin, output.winnerHeroId());
        assertEquals(new GameOutput.HeroInGame(thorin, "Thorin", aria, 2, 12, 12), output.heroes().get(0));
        assertEquals(new GameOutput.HeroInGame(eldrin, "Eldrin", bram, 1, 10, 10), output.heroes().get(1));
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

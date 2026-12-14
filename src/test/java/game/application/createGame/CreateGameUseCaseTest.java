package game.application.createGame;

import game.application.GameOutput;
import game.application.port.HeroStats;
import game.application.port.HeroStatsProvider;
import game.domain.GameId;
import game.domain.exception.InvalidGameException;
import game.infrastructure.InMemoryGameRepository;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreateGameUseCaseTest {

    private final UUID lobby = UUID.randomUUID();
    private final UUID aria = UUID.randomUUID();
    private final UUID bram = UUID.randomUUID();
    private final UUID ariaHero = UUID.randomUUID();
    private final UUID bramHero = UUID.randomUUID();

    private final InMemoryGameRepository repository = new InMemoryGameRepository();
    private final FakeHeroStats heroes = new FakeHeroStats();
    private final CreateGameUseCase useCase = new CreateGameUseCase(repository, heroes);

    @Test
    void createsAGameWithExactlyTheSelectedHeroesAtFullHealth() {
        heroes.add(ariaHero, "Aria", 11);
        heroes.add(bramHero, "Bram", 14);

        GameOutput game = useCase.execute(new CreateGameCommand(lobby, List.of(
                new CreateGameCommand.Seat(aria, ariaHero),
                new CreateGameCommand.Seat(bram, bramHero))));

        assertEquals("g-1", game.id());
        assertEquals(lobby, game.lobbyId());
        assertEquals("FREE_FOR_ALL", game.mode());
        assertEquals("IN_PROGRESS", game.state());
        assertNull(game.winnerHeroId());
        assertEquals(List.of(
                new GameOutput.HeroInGame(ariaHero, "Aria", aria, 1, 11, 11),
                new GameOutput.HeroInGame(bramHero, "Bram", bram, 1, 14, 14)), game.heroes());
        assertTrue(repository.findById(new GameId("g-1")).isPresent());
    }

    @Test
    void eachGameGetsItsOwnIdentifier() {
        heroes.add(ariaHero, "Aria", 11);
        heroes.add(bramHero, "Bram", 14);
        CreateGameCommand command = new CreateGameCommand(lobby, List.of(
                new CreateGameCommand.Seat(aria, ariaHero),
                new CreateGameCommand.Seat(bram, bramHero)));

        assertEquals("g-1", useCase.execute(command).id());
        assertEquals("g-2", useCase.execute(command).id());
    }

    @Test
    void refusesAnUnknownHeroWithoutSavingAnything() {
        heroes.add(ariaHero, "Aria", 11);

        assertThrows(UnknownGameHeroException.class, () -> useCase.execute(new CreateGameCommand(lobby, List.of(
                new CreateGameCommand.Seat(aria, ariaHero),
                new CreateGameCommand.Seat(bram, bramHero)))));

        assertTrue(repository.findById(new GameId("g-1")).isEmpty());
    }

    @Test
    void refusesAGameWithASinglePlayer() {
        heroes.add(ariaHero, "Aria", 11);

        assertThrows(InvalidGameException.class, () -> useCase.execute(new CreateGameCommand(lobby, List.of(
                new CreateGameCommand.Seat(aria, ariaHero)))));
    }

    private static final class FakeHeroStats implements HeroStatsProvider {

        private final Map<UUID, HeroStats> heroes = new HashMap<>();

        void add(UUID heroId, String name, int maxHitPoints) {
            heroes.put(heroId, new HeroStats(name, 1, maxHitPoints));
        }

        @Override
        public Optional<HeroStats> findById(UUID heroId) {
            return Optional.ofNullable(heroes.get(heroId));
        }
    }
}

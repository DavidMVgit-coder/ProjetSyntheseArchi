package lobby.infrastructure;

import game.application.createGame.CreateGameUseCase;
import game.application.port.HeroStats;
import game.infrastructure.InMemoryGameRepository;
import lobby.application.port.StartedGame;
import lobby.domain.Seat;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GameModuleLauncherTest {

    @Test
    void createsTheGameInTheGameModuleAndTranslatesIt() {
        UUID lobby = UUID.randomUUID();
        UUID aria = UUID.randomUUID();
        UUID bram = UUID.randomUUID();
        UUID ariaHero = UUID.randomUUID();
        UUID bramHero = UUID.randomUUID();
        Map<UUID, HeroStats> heroes = Map.of(
                ariaHero, new HeroStats("Aria", 1, 11),
                bramHero, new HeroStats("Bram", 1, 14));
        GameModuleLauncher launcher = new GameModuleLauncher(new CreateGameUseCase(
                new InMemoryGameRepository(), heroId -> Optional.ofNullable(heroes.get(heroId))));

        StartedGame game = launcher.launch(lobby, List.of(new Seat(aria, ariaHero), new Seat(bram, bramHero)));

        assertEquals(new StartedGame("g-1", lobby, "IN_PROGRESS", List.of(
                new StartedGame.Participant(aria, ariaHero, "Aria", 11, 11),
                new StartedGame.Participant(bram, bramHero, "Bram", 14, 14))), game);
    }
}

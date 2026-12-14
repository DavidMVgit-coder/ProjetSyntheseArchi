package game.application.checkHeroInGame;

import game.domain.Game;
import game.domain.Participant;
import game.infrastructure.InMemoryGameRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CheckHeroInGameUseCaseTest {

    private final InMemoryGameRepository repository = new InMemoryGameRepository();
    private final CheckHeroInGameUseCase useCase = new CheckHeroInGameUseCase(repository);
    private final UUID thorin = UUID.randomUUID();
    private final UUID eldrin = UUID.randomUUID();

    @Test
    void aHeroOfAGameInProgressIsInGame() {
        startGame();

        assertTrue(useCase.isInGameInProgress(thorin));
    }

    @Test
    void aHeroWhoseGameIsFinishedIsFreeToJoinAnotherLobby() {
        Game game = startGame();
        game.damage(eldrin, 99);

        assertFalse(useCase.isInGameInProgress(thorin));
        assertFalse(useCase.isInGameInProgress(eldrin));
    }

    @Test
    void aHeroWithoutAnyGameIsNotInGame() {
        assertFalse(useCase.isInGameInProgress(UUID.randomUUID()));
    }

    private Game startGame() {
        Game game = new Game(repository.nextId(), UUID.randomUUID(), List.of(
                Participant.withFullHealth(UUID.randomUUID(), thorin, "Thorin", 15),
                Participant.withFullHealth(UUID.randomUUID(), eldrin, "Eldrin", 10)));
        repository.create(game);
        return game;
    }
}

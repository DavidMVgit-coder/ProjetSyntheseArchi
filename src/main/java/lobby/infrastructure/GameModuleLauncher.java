package lobby.infrastructure;

import game.application.GameOutput;
import game.application.createGame.CreateGameCommand;
import game.application.createGame.CreateGameUseCase;
import lobby.application.port.GameLauncher;
import lobby.application.port.StartedGame;
import lobby.domain.Seat;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class GameModuleLauncher implements GameLauncher {

    private final CreateGameUseCase createGameUseCase;

    public GameModuleLauncher(CreateGameUseCase createGameUseCase) {
        this.createGameUseCase = Objects.requireNonNull(createGameUseCase);
    }

    @Override
    public StartedGame launch(UUID lobbyId, List<Seat> seats) {
        List<CreateGameCommand.Seat> gameSeats = seats.stream()
                .map(seat -> new CreateGameCommand.Seat(seat.playerId(), seat.heroId()))
                .toList();

        GameOutput game = createGameUseCase.execute(new CreateGameCommand(lobbyId, gameSeats));

        return new StartedGame(
                game.id(),
                game.lobbyId(),
                game.status(),
                game.participants().stream()
                        .map(participant -> new StartedGame.Participant(
                                participant.playerId(),
                                participant.heroId(),
                                participant.heroName(),
                                participant.currentHitPoints(),
                                participant.maxHitPoints()))
                        .toList());
    }
}

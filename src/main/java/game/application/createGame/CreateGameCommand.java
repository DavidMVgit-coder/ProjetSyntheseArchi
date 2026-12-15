package game.application.createGame;

import java.util.List;
import java.util.UUID;

public record CreateGameCommand(UUID lobbyId, List<Seat> seats) {

    public CreateGameCommand {
        seats = List.copyOf(seats);
    }

    public record Seat(UUID playerId, UUID heroId) {
    }
}

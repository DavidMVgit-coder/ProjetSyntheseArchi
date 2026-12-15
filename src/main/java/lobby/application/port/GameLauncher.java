package lobby.application.port;

import lobby.domain.Seat;

import java.util.List;
import java.util.UUID;

public interface GameLauncher {

    StartedGame launch(UUID lobbyId, List<Seat> seats);
}

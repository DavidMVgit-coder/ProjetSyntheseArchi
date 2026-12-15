package lobby.application.startGame;

import lobby.application.LobbyNotFoundException;
import lobby.application.port.GameLauncher;
import lobby.application.port.LobbyRepository;
import lobby.application.port.StartedGame;
import lobby.domain.Lobby;
import lobby.domain.Seat;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class StartGameUseCase {

    private final LobbyRepository lobbyRepository;
    private final GameLauncher gameLauncher;

    public StartGameUseCase(LobbyRepository lobbyRepository, GameLauncher gameLauncher) {
        this.lobbyRepository = Objects.requireNonNull(lobbyRepository);
        this.gameLauncher = Objects.requireNonNull(gameLauncher);
    }

    public StartedGame execute(UUID lobbyId, UUID authenticatedPlayerId) {
        Objects.requireNonNull(authenticatedPlayerId, "Le joueur authentifié est obligatoire.");

        synchronized (lobbyRepository) {
            Lobby lobby = lobbyRepository.findById(lobbyId)
                    .orElseThrow(() -> new LobbyNotFoundException(lobbyId));

            List<Seat> seats = lobby.seatsForNewGame(authenticatedPlayerId);
            StartedGame game = gameLauncher.launch(lobby.getId(), seats);

            lobby.startGame(authenticatedPlayerId);
            lobbyRepository.save(lobby);

            return game;
        }
    }
}

package lobby.application.getLobby;

import lobby.application.LobbyNotFoundException;
import lobby.application.LobbyOutput;
import lobby.application.LobbyOutputMapper;
import lobby.application.port.LobbyRepository;
import lobby.domain.Lobby;

import java.util.Objects;
import java.util.UUID;

public class GetLobbyUseCase {

    private final LobbyRepository repository;
    private final LobbyOutputMapper outputMapper;

    public GetLobbyUseCase(LobbyRepository repository, LobbyOutputMapper outputMapper) {
        this.repository = Objects.requireNonNull(repository);
        this.outputMapper = Objects.requireNonNull(outputMapper);
    }

    public LobbyOutput execute(UUID lobbyId) {
        Objects.requireNonNull(lobbyId, "L'identifiant du lobby est obligatoire.");

        Lobby lobby = repository.findById(lobbyId)
                .orElseThrow(() -> new LobbyNotFoundException(lobbyId));

        return outputMapper.toOutput(lobby);
    }
}

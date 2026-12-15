package lobby.application.createLobby;

import lobby.application.LobbyOutput;
import lobby.application.LobbyOutputMapper;
import lobby.application.port.LobbyRepository;
import lobby.domain.Lobby;
import lobby.domain.exception.PlayerAlreadyInOpenLobbyException;

import java.util.Objects;
import java.util.UUID;

public class CreateLobbyUseCase {

    private final LobbyRepository repository;
    private final LobbyOutputMapper outputMapper;

    public CreateLobbyUseCase(LobbyRepository repository, LobbyOutputMapper outputMapper) {
        this.repository = Objects.requireNonNull(repository);
        this.outputMapper = Objects.requireNonNull(outputMapper);
    }

    public LobbyOutput execute(UUID authenticatedPlayerId) {
        Objects.requireNonNull(authenticatedPlayerId, "L'identifiant de l'hôte est obligatoire.");

        synchronized (repository) {
            if (repository.existsOpenLobbyWithMember(authenticatedPlayerId)) {
                throw new PlayerAlreadyInOpenLobbyException(authenticatedPlayerId);
            }

            Lobby lobby = new Lobby(authenticatedPlayerId);
            repository.create(lobby);

            return outputMapper.toOutput(lobby);
        }
    }
}

package lobby.application.joinLobby;

import lobby.application.LobbyNotFoundException;
import lobby.application.LobbyOutput;
import lobby.application.LobbyOutputMapper;
import lobby.application.port.LobbyRepository;
import lobby.domain.Lobby;
import lobby.domain.exception.PlayerAlreadyInOpenLobbyException;

import java.util.Objects;
import java.util.UUID;

public class JoinLobbyUseCase {

    private final LobbyRepository repository;
    private final LobbyOutputMapper outputMapper;

    public JoinLobbyUseCase(LobbyRepository repository, LobbyOutputMapper outputMapper) {
        this.repository = Objects.requireNonNull(repository);
        this.outputMapper = Objects.requireNonNull(outputMapper);
    }

    public LobbyOutput execute(UUID lobbyId, UUID authenticatedPlayerId) {
        Objects.requireNonNull(lobbyId, "L'identifiant du lobby est obligatoire.");
        Objects.requireNonNull(authenticatedPlayerId, "Le joueur authentifié est obligatoire.");

        synchronized (repository) {
            Lobby lobby = repository.findById(lobbyId)
                    .orElseThrow(() -> new LobbyNotFoundException(lobbyId));

            if (lobby.isJoinable() && !lobby.getMemberIds().contains(authenticatedPlayerId)
                    && repository.existsOpenLobbyWithMember(authenticatedPlayerId)) {
                throw new PlayerAlreadyInOpenLobbyException(authenticatedPlayerId);
            }

            lobby.join(authenticatedPlayerId);
            repository.save(lobby);
            return outputMapper.toOutput(lobby);
        }
    }
}

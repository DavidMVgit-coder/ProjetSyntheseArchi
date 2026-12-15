package lobby.application.port;

import lobby.domain.Lobby;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LobbyRepository {

    void create(Lobby lobby);

    Optional<Lobby> findById(UUID id);

    List<Lobby> findAll();

    void save(Lobby lobby);

    boolean existsOpenLobbyWithMember(UUID playerId);
}

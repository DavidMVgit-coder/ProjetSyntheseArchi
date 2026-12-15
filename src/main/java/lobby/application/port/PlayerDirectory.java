package lobby.application.port;

import java.util.Optional;
import java.util.UUID;

public interface PlayerDirectory {

    Optional<String> findPseudonym(UUID playerId);
}

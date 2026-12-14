package lobby.domain.exception;

import java.util.UUID;

public class AlreadyMemberException extends RuntimeException {

    public AlreadyMemberException(UUID playerId) {
        super("Le joueur '" + playerId + "' est déjà membre de ce lobby.");
    }
}

package lobby.domain.exception;

import java.util.UUID;

public class PlayerAlreadyMemberException extends RuntimeException {

    public PlayerAlreadyMemberException(UUID playerId) {
        super("Le joueur '" + playerId + "' est déjà membre de ce lobby.");
    }
}

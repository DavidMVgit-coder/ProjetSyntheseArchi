package lobby.domain.exception;

public class LobbyFullException extends RuntimeException {

    public LobbyFullException() {
        super("Le lobby est plein.");
    }
}

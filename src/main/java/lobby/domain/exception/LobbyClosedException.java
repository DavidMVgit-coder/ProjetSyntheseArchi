package lobby.domain.exception;

public class LobbyClosedException extends RuntimeException {

    public LobbyClosedException() {
        super("Le lobby est fermé.");
    }
}

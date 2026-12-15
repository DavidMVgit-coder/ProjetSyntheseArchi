package lobby.api;

public final class InvalidLobbyRequestException extends RuntimeException {

    public InvalidLobbyRequestException(String message) {
        super(message);
    }
}

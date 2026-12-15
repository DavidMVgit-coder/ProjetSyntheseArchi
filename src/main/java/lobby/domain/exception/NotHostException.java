package lobby.domain.exception;

public class NotHostException extends RuntimeException {

    public NotHostException() {
        super("Seul l'hôte du lobby peut lancer la partie.");
    }
}

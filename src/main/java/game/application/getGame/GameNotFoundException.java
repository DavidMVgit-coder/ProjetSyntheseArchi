package game.application.getGame;

public class GameNotFoundException extends RuntimeException {

    public GameNotFoundException(String gameId) {
        super("La partie '" + gameId + "' est introuvable.");
    }
}

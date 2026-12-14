package game.application.getGame;

public class GameAccessDeniedException extends RuntimeException {

    public GameAccessDeniedException() {
        super("Seuls les joueurs de la partie peuvent la consulter.");
    }
}

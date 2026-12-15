package player.application;

public class PlayerNotFoundException extends RuntimeException {

    public PlayerNotFoundException(String playerId) {
        super("Le joueur '" + playerId + "' est introuvable.");
    }
}

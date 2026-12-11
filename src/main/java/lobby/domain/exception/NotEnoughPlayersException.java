package lobby.domain.exception;

public class NotEnoughPlayersException extends RuntimeException {

    public NotEnoughPlayersException(int minimumPlayers) {
        super("Il faut au moins " + minimumPlayers + " joueurs dans le lobby pour lancer la partie.");
    }
}

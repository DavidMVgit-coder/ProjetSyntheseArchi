package lobby.domain.exception;

import java.util.List;
import java.util.UUID;

public class PlayersNotReadyException extends RuntimeException {

    private final List<UUID> playersWithoutHero;

    public PlayersNotReadyException(List<UUID> playersWithoutHero) {
        super("Chaque membre du lobby doit avoir sélectionné un héros avant le lancement.");
        this.playersWithoutHero = List.copyOf(playersWithoutHero);
    }

    public List<UUID> getPlayersWithoutHero() {
        return playersWithoutHero;
    }
}

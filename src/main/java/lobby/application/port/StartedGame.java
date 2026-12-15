package lobby.application.port;

import java.util.List;
import java.util.UUID;

public record StartedGame(String id, UUID lobbyId, String mode, String state, UUID winnerHeroId,
                          List<Hero> heroes) {

    public StartedGame {
        heroes = List.copyOf(heroes);
    }

    public record Hero(UUID id, String name, UUID playerId, int level, int currentHitPoints, int maxHitPoints) {
    }
}

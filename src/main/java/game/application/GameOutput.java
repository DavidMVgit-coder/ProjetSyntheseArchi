package game.application;

import java.util.List;
import java.util.UUID;

public record GameOutput(String id, UUID lobbyId, String mode, String state, UUID winnerHeroId,
                         List<HeroInGame> heroes) {

    public GameOutput {
        heroes = List.copyOf(heroes);
    }

    public record HeroInGame(UUID id, String name, UUID playerId, int level,
                             int currentHitPoints, int maxHitPoints) {
    }
}

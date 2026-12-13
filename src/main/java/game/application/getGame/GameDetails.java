package game.application.getGame;

import java.util.List;
import java.util.UUID;

public record GameDetails(String id, UUID lobbyId, String mode, String state, UUID winnerHeroId,
                          List<HeroInGame> heroes) {

    public record HeroInGame(UUID id, String name, UUID playerId, int level,
                             int currentHitPoints, int maxHitPoints) {
    }
}

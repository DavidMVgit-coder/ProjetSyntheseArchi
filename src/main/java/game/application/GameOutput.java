package game.application;

import java.util.List;
import java.util.UUID;

public record GameOutput(String id, UUID lobbyId, String status, List<ParticipantOutput> participants) {

    public record ParticipantOutput(UUID playerId, UUID heroId, String heroName,
                                    int currentHitPoints, int maxHitPoints) {
    }
}

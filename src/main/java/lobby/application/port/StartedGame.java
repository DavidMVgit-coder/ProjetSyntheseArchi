package lobby.application.port;

import java.util.List;
import java.util.UUID;

public record StartedGame(String id, UUID lobbyId, String status, List<Participant> participants) {

    public StartedGame {
        participants = List.copyOf(participants);
    }

    public record Participant(UUID playerId, UUID heroId, String heroName,
                              int currentHitPoints, int maxHitPoints) {
    }
}

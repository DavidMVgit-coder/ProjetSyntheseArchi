package lobby.application.listLobbies;

import java.util.UUID;

public record LobbySummaryOutput(
        UUID id,
        UUID hostId,
        int playerCount,
        int capacity) {
}

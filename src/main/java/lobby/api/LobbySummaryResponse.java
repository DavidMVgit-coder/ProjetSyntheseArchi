package lobby.api;

import lobby.application.listLobbies.LobbySummaryOutput;

import java.util.UUID;

public record LobbySummaryResponse(
        UUID id,
        UUID hostId,
        int playerCount,
        int maxPlayers) {

    public static LobbySummaryResponse from(LobbySummaryOutput output) {
        return new LobbySummaryResponse(output.id(), output.hostId(), output.playerCount(), output.capacity());
    }
}

package lobby.application.getLobby;

import java.util.List;
import java.util.UUID;

public record GetLobbyOutput(
        UUID id,
        UUID hostId,
        List<UUID> memberIds,
        int capacity,
        int availableSlots,
        String status) {

    public GetLobbyOutput {
        memberIds = List.copyOf(memberIds);
    }
}

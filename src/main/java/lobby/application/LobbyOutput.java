package lobby.application;

import java.util.List;
import java.util.UUID;

public record LobbyOutput(UUID id, String state, UUID hostId, List<Member> players, int availableSeats) {

    public LobbyOutput {
        players = List.copyOf(players);
    }

    public record Member(UUID playerId, String pseudonym, SelectedHero hero) {
    }

    public record SelectedHero(UUID id, String name) {
    }
}

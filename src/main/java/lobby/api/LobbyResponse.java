package lobby.api;

import lobby.application.LobbyOutput;

import java.util.List;
import java.util.UUID;

public record LobbyResponse(UUID id, String state, UUID hostId, List<Player> players, int availableSeats) {

    public record Player(UUID playerId, String pseudonym, Hero hero) {
    }

    public record Hero(UUID id, String name) {
    }

    public static LobbyResponse from(LobbyOutput output) {
        List<Player> players = output.players().stream()
                .map(member -> new Player(member.playerId(), member.pseudonym(),
                        member.hero() == null ? null : new Hero(member.hero().id(), member.hero().name())))
                .toList();
        return new LobbyResponse(output.id(), output.state(), output.hostId(), players, output.availableSeats());
    }
}

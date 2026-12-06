package lobby.api;

import lobby.application.port.StartedGame;

import java.util.List;
import java.util.UUID;

public record StartedGameResponse(String id, UUID lobbyId, String status, List<Participant> participants) {

    public record Participant(UUID playerId, UUID heroId, String heroName,
                              int currentHitPoints, int maxHitPoints) {
    }

    public static StartedGameResponse from(StartedGame game) {
        List<Participant> participants = game.participants().stream()
                .map(participant -> new Participant(
                        participant.playerId(),
                        participant.heroId(),
                        participant.heroName(),
                        participant.currentHitPoints(),
                        participant.maxHitPoints()))
                .toList();
        return new StartedGameResponse(game.id(), game.lobbyId(), game.status(), participants);
    }
}

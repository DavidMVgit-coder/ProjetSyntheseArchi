package game.application;

import game.domain.Game;

public final class GameOutputMapper {

    private GameOutputMapper() {
    }

    public static GameOutput toOutput(Game game) {
        return new GameOutput(
                game.getId().value(),
                game.getLobbyId(),
                game.getStatus().name(),
                game.getParticipants().stream()
                        .map(participant -> new GameOutput.ParticipantOutput(
                                participant.getPlayerId(),
                                participant.getHeroId(),
                                participant.getHeroName(),
                                participant.getCurrentHitPoints(),
                                participant.getMaxHitPoints()))
                        .toList());
    }
}

package game.application;

import game.application.port.HeroStats;
import game.application.port.HeroStatsProvider;
import game.domain.Game;
import game.domain.Participant;

import java.util.List;
import java.util.UUID;

public final class GameOutputMapper {

    private static final int DEFAULT_LEVEL = 1;

    private GameOutputMapper() {
    }

    public static GameOutput toOutput(Game game, HeroStatsProvider heroStatsProvider) {
        String state;
        UUID winnerHeroId;
        List<Participant> participants;
        synchronized (game) {
            state = game.getStatus().name();
            winnerHeroId = game.getWinnerHeroId().orElse(null);
            participants = game.getParticipants();
        }
        return new GameOutput(
                game.getId().value(),
                game.getLobbyId(),
                game.getMode().name(),
                state,
                winnerHeroId,
                participants.stream()
                        .map(participant -> toHeroInGame(participant, heroStatsProvider))
                        .toList());
    }

    private static GameOutput.HeroInGame toHeroInGame(Participant participant, HeroStatsProvider heroStatsProvider) {
        int level = heroStatsProvider.findById(participant.getHeroId())
                .map(HeroStats::level)
                .orElse(DEFAULT_LEVEL);
        return new GameOutput.HeroInGame(
                participant.getHeroId(),
                participant.getHeroName(),
                participant.getPlayerId(),
                level,
                participant.getCurrentHitPoints(),
                participant.getMaxHitPoints());
    }
}

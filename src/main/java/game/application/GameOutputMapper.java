package game.application;

import game.application.port.HeroStats;
import game.application.port.HeroStatsProvider;
import game.domain.Game;
import game.domain.Participant;

public final class GameOutputMapper {

    private static final int DEFAULT_LEVEL = 1;

    private GameOutputMapper() {
    }

    public static GameOutput toOutput(Game game, HeroStatsProvider heroStatsProvider) {
        synchronized (game) {
            return new GameOutput(
                    game.getId().value(),
                    game.getLobbyId(),
                    game.getMode().name(),
                    game.getStatus().name(),
                    game.getWinnerHeroId().orElse(null),
                    game.getParticipants().stream()
                            .map(participant -> toHeroInGame(participant, heroStatsProvider))
                            .toList());
        }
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

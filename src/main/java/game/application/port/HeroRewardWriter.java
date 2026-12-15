package game.application.port;

import game.domain.EliminationReward;

import java.util.UUID;

public interface HeroRewardWriter {

    EliminationReward rewardElimination(UUID heroId);
}

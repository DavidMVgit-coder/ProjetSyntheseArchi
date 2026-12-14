package game.infrastructure;

import game.application.port.HeroRewardWriter;
import game.domain.EliminationReward;
import hero.application.rewardHero.RewardHeroUseCase;

import java.util.Objects;
import java.util.UUID;

public final class HeroModuleRewardWriter implements HeroRewardWriter {

    private final RewardHeroUseCase rewardHeroUseCase;

    public HeroModuleRewardWriter(RewardHeroUseCase rewardHeroUseCase) {
        this.rewardHeroUseCase = Objects.requireNonNull(rewardHeroUseCase);
    }

    @Override
    public EliminationReward rewardElimination(UUID heroId) {
        RewardHeroUseCase.Output reward = rewardHeroUseCase.execute(heroId);
        return new EliminationReward(reward.experienceGained(), reward.hitPointsGained(),
                reward.itemGained().map(item -> new EliminationReward.Item(item.id(), item.name())));
    }
}

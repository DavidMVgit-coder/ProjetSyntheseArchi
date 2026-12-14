package game.infrastructure;

import game.application.port.HeroStats;
import game.application.port.HeroStatsProvider;
import hero.application.HeroOutput;
import hero.application.getHero.GetHeroUseCase;
import hero.application.getHero.HeroNotFoundException;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class HeroModuleStatsProvider implements HeroStatsProvider {

    private final GetHeroUseCase getHeroUseCase;

    public HeroModuleStatsProvider(GetHeroUseCase getHeroUseCase) {
        this.getHeroUseCase = Objects.requireNonNull(getHeroUseCase);
    }

    @Override
    public Optional<HeroStats> findById(UUID heroId) {
        try {
            HeroOutput hero = getHeroUseCase.execute(heroId.toString());
            return Optional.of(new HeroStats(hero.name(), hero.level(), hero.maxHitPoints()));
        } catch (HeroNotFoundException notFound) {
            return Optional.empty();
        }
    }
}

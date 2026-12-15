package hero.infrastructure;

import game.application.healHero.HealHeroInGameUseCase;
import hero.application.port.OngoingGameHealing;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class GameModuleHealing implements OngoingGameHealing {

    private final HealHeroInGameUseCase healHeroInGameUseCase;

    public GameModuleHealing(HealHeroInGameUseCase healHeroInGameUseCase) {
        this.healHeroInGameUseCase = Objects.requireNonNull(healHeroInGameUseCase);
    }

    @Override
    public Optional<Result> heal(UUID heroId, int healing) {
        return healHeroInGameUseCase.execute(heroId, healing)
                .map(output -> new Result(output.healed(), output.currentHitPoints(), output.maxHitPoints()));
    }
}

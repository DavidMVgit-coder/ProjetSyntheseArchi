package game.infrastructure;

import game.application.port.HeroCombatStatsProvider;
import hero.application.getHero.GetHeroCombatStatsUseCase;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class HeroModuleCombatStatsProvider implements HeroCombatStatsProvider {

    private final GetHeroCombatStatsUseCase getHeroCombatStatsUseCase;

    public HeroModuleCombatStatsProvider(GetHeroCombatStatsUseCase getHeroCombatStatsUseCase) {
        this.getHeroCombatStatsUseCase = Objects.requireNonNull(getHeroCombatStatsUseCase);
    }

    @Override
    public Optional<CombatStats> findById(UUID heroId) {
        return getHeroCombatStatsUseCase.execute(heroId).map(output -> new CombatStats(
                output.ownerId(), output.weaponId(), output.strengthModifier(), output.dexterityModifier(),
                output.armorClass()));
    }
}

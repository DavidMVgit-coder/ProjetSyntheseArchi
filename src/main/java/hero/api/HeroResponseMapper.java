package hero.api;

import hero.application.HeroOutput;

public final class HeroResponseMapper {

    public HeroResponse toResponse(HeroOutput output) {
        return new HeroResponse(
                output.id(),
                output.name(),
                output.species(),
                output.heroClass(),
                output.level(),
                output.experience(),
                output.currentHitPoints(),
                output.maxHitPoints(),
                output.currentMana(),
                output.maxMana(),
                output.armorClass(),
                output.characteristics(),
                output.weaponId(),
                output.armorId(),
                output.inventory());
    }
}
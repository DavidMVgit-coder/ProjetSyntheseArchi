package hero.application;

import hero.domain.Characteristic;
import hero.domain.Hero;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class HeroOutputMapper {

    public HeroOutput toOutput(Hero hero) {
        Map<String, Integer> stats = new LinkedHashMap<>();
        for (Characteristic characteristic : Characteristic.values()) {
            stats.put(characteristic.name(), hero.getCharacteristics().getValue(characteristic));
        }
        return new HeroOutput(
                hero.getHeroId().toString(),
                hero.getName().getValue(),
                hero.getSpecies().name(),
                hero.getHeroClass().name(),
                hero.getProgression().getLevel(),
                hero.getProgression().getExperience(),
                hero.getArmorClass(),
                hero.getHealthPoints().getCurrent(),
                hero.getHealthPoints().getMaximum(),
                hero.getManaPoints().getCurrent(),
                hero.getManaPoints().getMaximum(),
                hero.getWeaponId().orElse(null),
                hero.getArmorId().orElse(null),
                hero.getInventory(),
                Map.copyOf(stats));
    }
}
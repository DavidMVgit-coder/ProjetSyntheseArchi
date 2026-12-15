package hero.application;

import hero.application.port.EquipmentCatalog;
import hero.domain.Characteristic;
import hero.domain.Equipment;
import hero.domain.Hero;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class HeroOutputMapper {

    private final EquipmentCatalog equipmentCatalog;

    public HeroOutputMapper(EquipmentCatalog equipmentCatalog) {
        this.equipmentCatalog = Objects.requireNonNull(equipmentCatalog);
    }

    public HeroOutput toOutput(Hero hero) {
        Map<String, HeroOutput.Ability> abilities = new LinkedHashMap<>();
        for (Characteristic characteristic : Characteristic.values()) {
            abilities.put(characteristic.name().toLowerCase(Locale.ROOT), new HeroOutput.Ability(
                    hero.getCharacteristics().getValue(characteristic),
                    hero.getCharacteristics().getModifier(characteristic)));
        }

        return new HeroOutput(
                hero.getHeroId().toString(),
                hero.getOwnerId().map(UUID::toString).orElse(null),
                hero.getName().getValue(),
                hero.getSpecies().name(),
                hero.getHeroClass().name(),
                hero.getProgression().getLevel(),
                hero.getProgression().getExperience(),
                Collections.unmodifiableMap(abilities),
                hero.getArmorClass(),
                hero.getHealthPoints().getCurrent(),
                hero.getHealthPoints().getMaximum(),
                hero.getWeaponId().map(this::item).orElse(null),
                hero.getArmorId().map(this::item).orElse(null),
                hero.getInventory().stream().map(this::item).toList());
    }

    private HeroOutput.Item item(String equipmentId) {
        return new HeroOutput.Item(equipmentId,
                equipmentCatalog.findById(equipmentId).map(Equipment::name).orElse(null));
    }
}

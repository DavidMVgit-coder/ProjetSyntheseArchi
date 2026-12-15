package hero.application;

import hero.domain.Equipment;

public record EquipmentOutput(String id, String name, String type, String damageDie, String ability,
                              String category, Integer baseArmorClass, String healing) {

    public EquipmentOutput(String id, String name, String type) {
        this(id, name, type, null, null, null, null, null);
    }

    public static EquipmentOutput from(Equipment equipment) {
        return new EquipmentOutput(
                equipment.id(),
                equipment.name(),
                equipment.type().name(),
                equipment.damageDie(),
                equipment.ability() == null ? null : equipment.ability().name(),
                equipment.category() == null ? null : equipment.category().name(),
                equipment.baseArmorClass(),
                equipment.healing());
    }
}

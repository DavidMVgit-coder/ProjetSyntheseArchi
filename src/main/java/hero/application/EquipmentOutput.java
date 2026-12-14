package hero.application;

import hero.domain.Equipment;

public record EquipmentOutput(String id, String name, String type) {

    public static EquipmentOutput from(Equipment equipment) {
        return new EquipmentOutput(equipment.id(), equipment.name(), equipment.type().name());
    }
}

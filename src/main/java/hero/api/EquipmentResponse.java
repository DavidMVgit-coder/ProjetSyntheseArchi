package hero.api;

import hero.application.EquipmentOutput;

public record EquipmentResponse(String id, String name, String type) {

    public static EquipmentResponse from(EquipmentOutput output) {
        return new EquipmentResponse(output.id(), output.name(), output.type());
    }
}

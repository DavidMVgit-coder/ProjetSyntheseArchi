package hero.api;

import com.fasterxml.jackson.annotation.JsonValue;
import hero.application.EquipmentOutput;

import java.util.LinkedHashMap;
import java.util.Map;

public final class EquipmentResponse {

    private final Map<String, Object> fields;

    private EquipmentResponse(Map<String, Object> fields) {
        this.fields = fields;
    }

    public static EquipmentResponse from(EquipmentOutput output) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("id", output.id());
        fields.put("name", output.name());
        fields.put("type", output.type());
        switch (output.type()) {
            case "WEAPON" -> {
                fields.put("damageDie", output.damageDie());
                fields.put("ability", output.ability());
            }
            case "ARMOR" -> {
                fields.put("category", output.category());
                fields.put("baseArmorClass", output.baseArmorClass());
                fields.put("ability", output.ability());
            }
            case "POTION" -> fields.put("healing", output.healing());
            default -> {
            }
        }
        return new EquipmentResponse(fields);
    }

    @JsonValue
    public Map<String, Object> fields() {
        return fields;
    }
}

package hero.domain;

import java.util.Objects;

public record Equipment(String id, String name, EquipmentType type) {

    public Equipment {
        Objects.requireNonNull(id, "L'identifiant de l'équipement est obligatoire.");
        Objects.requireNonNull(name, "Le nom de l'équipement est obligatoire.");
        Objects.requireNonNull(type, "Le type de l'équipement est obligatoire.");
    }
}

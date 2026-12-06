package hero.application.port;

import hero.domain.Equipment;

import java.util.Optional;

public interface EquipmentCatalog {

    Optional<Equipment> findById(String equipmentId);
}

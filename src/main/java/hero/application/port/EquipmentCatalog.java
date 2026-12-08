package hero.application.port;

import hero.domain.Equipment;

import java.util.List;
import java.util.Optional;

public interface EquipmentCatalog {

    Optional<Equipment> findById(String equipmentId);

    /** Returns an unmodifiable list of the equipment in the catalog. */
    List<Equipment> findAll();
}

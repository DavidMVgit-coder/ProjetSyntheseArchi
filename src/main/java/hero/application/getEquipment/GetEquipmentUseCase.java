package hero.application.getEquipment;

import hero.application.EquipmentOutput;
import hero.application.equipHero.EquipmentNotFoundException;
import hero.application.port.EquipmentCatalog;

import java.util.Objects;

public final class GetEquipmentUseCase {

    private final EquipmentCatalog equipmentCatalog;

    public GetEquipmentUseCase(EquipmentCatalog equipmentCatalog) {
        this.equipmentCatalog = Objects.requireNonNull(equipmentCatalog);
    }

    public EquipmentOutput execute(String equipmentId) {
        return equipmentCatalog.findById(equipmentId)
                .map(EquipmentOutput::from)
                .orElseThrow(() -> new EquipmentNotFoundException(equipmentId));
    }
}

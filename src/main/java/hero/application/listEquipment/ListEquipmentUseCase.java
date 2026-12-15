package hero.application.listEquipment;

import hero.application.EquipmentOutput;
import hero.application.port.EquipmentCatalog;

import java.util.List;
import java.util.Objects;

public final class ListEquipmentUseCase {

    private final EquipmentCatalog equipmentCatalog;

    public ListEquipmentUseCase(EquipmentCatalog equipmentCatalog) {
        this.equipmentCatalog = Objects.requireNonNull(equipmentCatalog);
    }

    public List<EquipmentOutput> execute() {
        return equipmentCatalog.findAll().stream()
                .map(EquipmentOutput::from)
                .toList();
    }
}

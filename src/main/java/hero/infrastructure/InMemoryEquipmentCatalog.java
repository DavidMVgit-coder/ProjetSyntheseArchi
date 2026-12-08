package hero.infrastructure;

import hero.application.port.EquipmentCatalog;
import hero.domain.Equipment;
import hero.domain.EquipmentType;

import java.util.List;
import java.util.Optional;

public class InMemoryEquipmentCatalog implements EquipmentCatalog {

    private static final List<Equipment> EQUIPMENT = List.of(
            new Equipment("longsword", "Épée longue", EquipmentType.WEAPON),
            new Equipment("axe", "Hache", EquipmentType.WEAPON),
            new Equipment("mace", "Masse", EquipmentType.WEAPON),
            new Equipment("dagger", "Dague", EquipmentType.WEAPON),
            new Equipment("bow", "Arc", EquipmentType.WEAPON),
            new Equipment("staff", "Bâton", EquipmentType.WEAPON),
            new Equipment("leather-armor", "Armure de cuir", EquipmentType.ARMOR),
            new Equipment("chain-mail", "Armure de mailles", EquipmentType.ARMOR),
            new Equipment("healing-potion", "Potion de soin", EquipmentType.POTION));

    @Override
    public Optional<Equipment> findById(String equipmentId) {
        return EQUIPMENT.stream()
                .filter(equipment -> equipment.id().equals(equipmentId))
                .findFirst();
    }

    @Override
    public List<Equipment> findAll() {
        return EQUIPMENT;
    }
}

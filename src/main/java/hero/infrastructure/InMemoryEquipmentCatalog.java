package hero.infrastructure;

import hero.application.port.EquipmentCatalog;
import hero.domain.ArmorCategory;
import hero.domain.Characteristic;
import hero.domain.Equipment;

import java.util.List;
import java.util.Optional;

public class InMemoryEquipmentCatalog implements EquipmentCatalog {

    private static final List<Equipment> EQUIPMENT = List.of(
            Equipment.weapon("longsword", "Épée longue", "1d8", Characteristic.STRENGTH),
            Equipment.weapon("axe", "Hache", "1d10", Characteristic.STRENGTH),
            Equipment.weapon("mace", "Masse", "1d6", Characteristic.STRENGTH),
            Equipment.weapon("dagger", "Dague", "1d4", Characteristic.DEXTERITY),
            Equipment.weapon("bow", "Arc", "1d8", Characteristic.DEXTERITY),
            Equipment.weapon("staff", "Bâton", "1d6", Characteristic.STRENGTH),
            Equipment.armor("leather-armor", "Armure de cuir", ArmorCategory.LIGHT, 11, Characteristic.DEXTERITY),
            Equipment.armor("chain-mail", "Armure de mailles", ArmorCategory.HEAVY, 16, null),
            Equipment.potion("healing-potion", "Potion de soin", "2d4 + 2"));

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

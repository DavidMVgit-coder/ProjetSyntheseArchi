package hero.infrastructure;

import hero.application.port.EquipmentCatalog;
import hero.domain.Equipment;
import hero.domain.EquipmentType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryEquipmentCatalogTest {

    private final EquipmentCatalog catalog = new InMemoryEquipmentCatalog();

    @Test
    void listsTheExistingCatalogEquipment() {
        List<Equipment> equipment = catalog.findAll();

        assertEquals(9, equipment.size());
        assertTrue(equipment.contains(new Equipment("dagger", "Dague", EquipmentType.WEAPON)));
        assertTrue(equipment.contains(new Equipment("leather-armor", "Armure de cuir", EquipmentType.ARMOR)));
        assertTrue(equipment.contains(new Equipment("healing-potion", "Potion de soin", EquipmentType.POTION)));
    }

    @Test
    void findsEveryListedEquipmentById() {
        for (Equipment equipment : catalog.findAll()) {
            assertEquals(equipment, catalog.findById(equipment.id()).orElseThrow());
        }
    }

    @Test
    void returnsAnUnmodifiableList() {
        List<Equipment> equipment = catalog.findAll();

        assertThrows(UnsupportedOperationException.class, equipment::clear);
    }
}

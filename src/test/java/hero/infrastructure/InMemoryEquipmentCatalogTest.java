package hero.infrastructure;

import hero.application.port.EquipmentCatalog;
import hero.domain.ArmorCategory;
import hero.domain.Characteristic;
import hero.domain.Equipment;
import hero.domain.EquipmentType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryEquipmentCatalogTest {

    private final EquipmentCatalog catalog = new InMemoryEquipmentCatalog();

    @Test
    void listsTheExistingCatalogEquipment() {
        List<Equipment> equipment = catalog.findAll();

        assertEquals(9, equipment.size());
        assertTrue(equipment.contains(Equipment.weapon("dagger", "Dague", "1d4", Characteristic.DEXTERITY)));
        assertTrue(equipment.contains(
                Equipment.armor("leather-armor", "Armure de cuir", ArmorCategory.LIGHT, 11, Characteristic.DEXTERITY)));
        assertTrue(equipment.contains(Equipment.potion("healing-potion", "Potion de soin", "2d4 + 2")));
    }

    @Test
    void containsTheSixWeaponsWithTheirDamageDieAndAbility() {
        assertWeapon("longsword", "Épée longue", "1d8", Characteristic.STRENGTH);
        assertWeapon("axe", "Hache", "1d10", Characteristic.STRENGTH);
        assertWeapon("mace", "Masse", "1d6", Characteristic.STRENGTH);
        assertWeapon("dagger", "Dague", "1d4", Characteristic.DEXTERITY);
        assertWeapon("bow", "Arc", "1d8", Characteristic.DEXTERITY);
        assertWeapon("staff", "Bâton", "1d6", Characteristic.STRENGTH);
    }

    @Test
    void containsTheTwoArmorsWithTheirCategoryAndArmorClass() {
        Equipment leather = catalog.findById("leather-armor").orElseThrow();
        assertEquals(EquipmentType.ARMOR, leather.type());
        assertEquals(ArmorCategory.LIGHT, leather.category());
        assertEquals(11, leather.baseArmorClass());
        assertEquals(Characteristic.DEXTERITY, leather.ability());

        Equipment chainMail = catalog.findById("chain-mail").orElseThrow();
        assertEquals(EquipmentType.ARMOR, chainMail.type());
        assertEquals(ArmorCategory.HEAVY, chainMail.category());
        assertEquals(16, chainMail.baseArmorClass());
        assertNull(chainMail.ability());
    }

    @Test
    void containsTheHealingPotion() {
        Equipment potion = catalog.findById("healing-potion").orElseThrow();

        assertEquals(EquipmentType.POTION, potion.type());
        assertEquals("2d4 + 2", potion.healing());
    }

    @Test
    void doesNotContainFists() {
        assertTrue(catalog.findById("fists").isEmpty());
        assertTrue(catalog.findAll().stream().noneMatch(equipment -> equipment.name().equalsIgnoreCase("Poings")));
    }

    private void assertWeapon(String id, String name, String damageDie, Characteristic ability) {
        Equipment weapon = catalog.findById(id).orElseThrow();
        assertEquals(name, weapon.name());
        assertEquals(EquipmentType.WEAPON, weapon.type());
        assertEquals(damageDie, weapon.damageDie());
        assertEquals(ability, weapon.ability());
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

package hero.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EquipmentTest {

    @Test
    void aWeaponHasADamageDieAndAnAbility() {
        Equipment axe = Equipment.weapon("axe", "Hache", "1d10", Characteristic.STRENGTH);

        assertEquals(EquipmentType.WEAPON, axe.type());
        assertEquals("1d10", axe.damageDie());
        assertEquals(Characteristic.STRENGTH, axe.ability());
    }

    @Test
    void anArmorHasACategoryAndABaseArmorClassAndMayAddNoAbility() {
        Equipment chainMail = Equipment.armor("chain-mail", "Armure de mailles", ArmorCategory.HEAVY, 16, null);

        assertEquals(EquipmentType.ARMOR, chainMail.type());
        assertEquals(ArmorCategory.HEAVY, chainMail.category());
        assertEquals(16, chainMail.baseArmorClass());
        assertNull(chainMail.ability());
    }

    @Test
    void aPotionHasAHealing() {
        Equipment potion = Equipment.potion("healing-potion", "Potion de soin", "2d4 + 2");

        assertEquals(EquipmentType.POTION, potion.type());
        assertEquals("2d4 + 2", potion.healing());
    }

    @Test
    void anEquipmentWithoutDetailsStillExists() {
        Equipment dagger = new Equipment("dagger", "Dague", EquipmentType.WEAPON);

        assertNull(dagger.damageDie());
        assertNull(dagger.ability());
    }

    @Test
    void refusesDetailsThatDoNotMatchTheType() {
        assertThrows(IllegalArgumentException.class, () -> new Equipment("p", "Potion", EquipmentType.POTION,
                "1d4", null, null, null, "2d4 + 2"));
        assertThrows(IllegalArgumentException.class, () -> new Equipment("a", "Armure", EquipmentType.ARMOR,
                null, null, ArmorCategory.LIGHT, 11, "2d4 + 2"));
        assertThrows(IllegalArgumentException.class, () -> new Equipment("w", "Arme", EquipmentType.WEAPON,
                "1d4", Characteristic.DEXTERITY, ArmorCategory.LIGHT, null, null));
        assertThrows(IllegalArgumentException.class, () -> new Equipment("p", "Potion", EquipmentType.POTION,
                null, Characteristic.WISDOM, null, null, "2d4 + 2"));
    }

    @Test
    void requiresAnIdANameAndAType() {
        assertThrows(NullPointerException.class, () -> new Equipment(null, "Dague", EquipmentType.WEAPON));
        assertThrows(NullPointerException.class, () -> new Equipment("dagger", null, EquipmentType.WEAPON));
        assertThrows(NullPointerException.class, () -> new Equipment("dagger", "Dague", null));
    }
}

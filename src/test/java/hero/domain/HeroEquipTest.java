package hero.domain;

import hero.domain.exception.EquipmentNotAllowedException;
import hero.domain.exception.ItemNotInInventoryException;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HeroEquipTest {

    private static final Equipment LONGSWORD = new Equipment("longsword", "Épée longue", EquipmentType.WEAPON);
    private static final Equipment DAGGER = new Equipment("dagger", "Dague", EquipmentType.WEAPON);
    private static final Equipment AXE = new Equipment("axe", "Hache", EquipmentType.WEAPON);
    private static final Equipment LEATHER = Equipment.armor("leather-armor", "Armure de cuir", ArmorCategory.LIGHT, 11, Characteristic.DEXTERITY);
    private static final Equipment CHAIN_MAIL = Equipment.armor("chain-mail", "Armure de mailles", ArmorCategory.HEAVY, 16, null);
    private static final Equipment POTION = new Equipment("healing-potion", "Potion de soin", EquipmentType.POTION);

    @Test
    void aHeroEquipsAWeaponFromTheirInventory() {
        Hero warrior = hero(HeroClass.WARRIOR);
        warrior.addToInventory("longsword");

        warrior.equipWeapon(LONGSWORD);

        assertEquals(Optional.of("longsword"), warrior.getWeaponId());
    }

    @Test
    void aHeroEquipsAnArmorFromTheirInventory() {
        Hero warrior = hero(HeroClass.WARRIOR);
        warrior.addToInventory("chain-mail");

        warrior.equipArmor(CHAIN_MAIL);

        assertEquals(Optional.of("chain-mail"), warrior.getArmorId());
    }

    @Test
    void aHeroCannotEquipAnItemTheyDoNotOwn() {
        Hero warrior = hero(HeroClass.WARRIOR);

        assertThrows(ItemNotInInventoryException.class, () -> warrior.equipWeapon(LONGSWORD));
    }

    @Test
    void aRangerCannotEquipAnAxe() {
        Hero ranger = hero(HeroClass.RANGER);
        ranger.addToInventory("axe");

        assertThrows(EquipmentNotAllowedException.class, () -> ranger.equipWeapon(AXE));
    }

    @Test
    void aRangerCannotWearChainMail() {
        Hero ranger = hero(HeroClass.RANGER);
        ranger.addToInventory("chain-mail");

        assertThrows(EquipmentNotAllowedException.class, () -> ranger.equipArmor(CHAIN_MAIL));
    }

    @Test
    void anArmorCannotBeEquippedAsAWeapon() {
        Hero warrior = hero(HeroClass.WARRIOR);
        warrior.addToInventory("leather-armor");

        assertThrows(EquipmentNotAllowedException.class, () -> warrior.equipWeapon(LEATHER));
    }

    @Test
    void aWeaponCannotBeWornAsAnArmor() {
        Hero warrior = hero(HeroClass.WARRIOR);
        warrior.addToInventory("dagger");

        assertThrows(EquipmentNotAllowedException.class, () -> warrior.equipArmor(DAGGER));
    }

    @Test
    void aPotionCannotBeEquipped() {
        Hero warrior = hero(HeroClass.WARRIOR);
        warrior.addToInventory("healing-potion");

        assertThrows(EquipmentNotAllowedException.class, () -> warrior.equipWeapon(POTION));
    }

    @Test
    void aNewWeaponReplacesThePreviousOneWhichStaysInTheInventory() {
        Hero warrior = hero(HeroClass.WARRIOR);
        warrior.addToInventory("longsword");
        warrior.addToInventory("dagger");
        warrior.equipWeapon(LONGSWORD);

        warrior.equipWeapon(DAGGER);

        assertEquals(Optional.of("dagger"), warrior.getWeaponId());
        assertEquals(List.of("longsword", "dagger"), warrior.getInventory());
    }

    @Test
    void equippingTheSameWeaponTwiceIsNotAnError() {
        Hero warrior = hero(HeroClass.WARRIOR);
        warrior.addToInventory("longsword");
        warrior.equipWeapon(LONGSWORD);

        warrior.equipWeapon(LONGSWORD);

        assertEquals(Optional.of("longsword"), warrior.getWeaponId());
    }

    @Test
    void unequippingAWeaponKeepsTheArmorAndEveryCopyInTheInventory() {
        Hero warrior = equippedWarrior();
        warrior.addToInventory("longsword");

        warrior.unequipWeapon();

        assertEquals(Optional.empty(), warrior.getWeaponId());
        assertEquals(Optional.of("chain-mail"), warrior.getArmorId());
        assertEquals(List.of("longsword", "chain-mail", "longsword"), warrior.getInventory());
    }

    @Test
    void unequippingArmorRestoresTheUnarmoredDefenseAndKeepsTheWeapon() {
        Hero warrior = equippedWarrior();

        warrior.unequipArmor();

        assertEquals(Optional.empty(), warrior.getArmorId());
        assertEquals(12, warrior.getArmorClass());
        assertEquals(Optional.of("longsword"), warrior.getWeaponId());
        assertEquals(List.of("longsword", "chain-mail"), warrior.getInventory());
    }

    @Test
    void unequippingEmptySlotsLeavesTheHeroUnchanged() {
        Hero warrior = hero(HeroClass.WARRIOR);

        warrior.unequipWeapon();
        warrior.unequipArmor();

        assertEquals(Optional.empty(), warrior.getWeaponId());
        assertEquals(Optional.empty(), warrior.getArmorId());
        assertEquals(List.of(), warrior.getInventory());
    }

    @Test
    void armorClassDependsOnTheWornArmor() {
        Hero warrior = hero(HeroClass.WARRIOR, 14);
        warrior.addToInventory("leather-armor");
        warrior.addToInventory("chain-mail");

        assertEquals(12, warrior.getArmorClass());

        warrior.equipArmor(LEATHER);
        assertEquals(13, warrior.getArmorClass());

        warrior.equipArmor(CHAIN_MAIL);
        assertEquals(16, warrior.getArmorClass());
    }

    private static Hero equippedWarrior() {
        Hero warrior = hero(HeroClass.WARRIOR, 14);
        warrior.addToInventory(LONGSWORD.id());
        warrior.addToInventory(CHAIN_MAIL.id());
        warrior.equipWeapon(LONGSWORD);
        warrior.equipArmor(CHAIN_MAIL);
        return warrior;
    }

    private static Hero hero(HeroClass heroClass) {
        return hero(heroClass, 10);
    }

    private static Hero hero(HeroClass heroClass, int dexterity) {
        Map<Characteristic, Integer> values = new EnumMap<>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            values.put(characteristic, 10);
        }
        values.put(Characteristic.DEXTERITY, dexterity);
        return HeroFactory.createHeroLevel1(new HeroName("Thorin"), Species.DWARF, heroClass, values);
    }
}

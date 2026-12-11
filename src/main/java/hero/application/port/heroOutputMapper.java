package application;

import application.HeroSheetOutput.Abilities;
import application.HeroSheetOutput.Ability;
import application.HeroSheetOutput.ArmorOutput;
import application.HeroSheetOutput.InventoryItemOutput;
import application.HeroSheetOutput.Points;
import application.HeroSheetOutput.WeaponOutput;
import domain.caracteristiques.Characteristic;
import domain.caracteristiques.CharacteristicSet;
import domain.entites.Hero;
import domain.equipment.Armor;
import domain.equipment.HeroEquipment;
import domain.equipment.weapon.Weapon;

import java.util.List;

public final class HeroOutputMapper {

    public HeroSheetOutput toSheet(Hero hero) {
        HeroEquipment equipment = hero.getEquipment();
        List<InventoryItemOutput> inventory = equipment.getInventory().getItems().stream()
                .map(item -> new InventoryItemOutput(item.getDisplayName()))
                .toList();

        return new HeroSheetOutput(
                hero.getHeroId().toString(),
                hero.getName().getValue(),
                hero.getSpecies().name(),
                hero.getHeroClass().name(),
                hero.getProgression().getLevel(),
                hero.getProgression().getExperience(),
                toAbilities(hero.getCharacteristics()),
                new Points(hero.getHealthPoints().getCurrent(), hero.getHealthPoints().getMaximum()),
                new Points(hero.getManaPoints().getCurrent(), hero.getManaPoints().getMaximum()),
                equipment.getEquippedWeapon().map(HeroOutputMapper::toWeapon).orElse(null),
                equipment.getEquippedArmor().map(HeroOutputMapper::toArmor).orElse(null),
                inventory);
    }

    public HeroSummaryOutput toSummary(Hero hero) {
        return new HeroSummaryOutput(
                hero.getHeroId().toString(),
                hero.getName().getValue(),
                hero.getSpecies().name(),
                hero.getHeroClass().name(),
                hero.getProgression().getLevel());
    }

    private static Abilities toAbilities(CharacteristicSet characteristics) {
        return new Abilities(
                toAbility(characteristics, Characteristic.STRENGTH),
                toAbility(characteristics, Characteristic.DEXTERITY),
                toAbility(characteristics, Characteristic.CONSTITUTION),
                toAbility(characteristics, Characteristic.INTELLIGENCE),
                toAbility(characteristics, Characteristic.WISDOM),
                toAbility(characteristics, Characteristic.CHARISMA));
    }

    private static Ability toAbility(CharacteristicSet characteristics, Characteristic characteristic) {
        return new Ability(characteristics.getValue(characteristic), characteristics.getModifier(characteristic));
    }

    private static WeaponOutput toWeapon(Weapon weapon) {
        return new WeaponOutput(weapon.getDisplayName(), weapon.getDamage());
    }

    private static ArmorOutput toArmor(Armor armor) {
        return new ArmorOutput(armor.getDisplayName(), armor.getArmorType().name(), armor.getProtection());
    }
}

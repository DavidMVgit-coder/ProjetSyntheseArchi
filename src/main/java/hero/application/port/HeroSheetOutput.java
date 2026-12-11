package application;

import java.util.List;

public record HeroSheetOutput(
        String id,
        String name,
        String species,
        String heroClass,
        int level,
        int experience,
        Abilities abilities,
        Points hitPoints,
        Points mana,
        WeaponOutput weapon,
        ArmorOutput armor,
        List<InventoryItemOutput> inventory) {

    public record Abilities(
            Ability strength,
            Ability dexterity,
            Ability constitution,
            Ability intelligence,
            Ability wisdom,
            Ability charisma) {
    }

    public record Ability(int score, int modifier) {
    }

    public record Points(int current, int max) {
    }

    public record WeaponOutput(String name, int damage) {
    }

    public record ArmorOutput(String name, String type, int protection) {
    }

    public record InventoryItemOutput(String name) {
    }
}

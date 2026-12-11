package api.hero;

import java.util.List;


public record HeroSheetResponse(
        String id,
        String name,
        String species,
        String heroClass,
        int level,
        int experience,
        Abilities abilities,
        Points hitPoints,
        Points mana,
        Weapon weapon,
        Armor armor,
        List<InventoryItem> inventory) {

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

    public record Weapon(String name, int damage) {
    }

    public record Armor(String name, String type, int protection) {
    }

    public record InventoryItem(String name) {
    }
}

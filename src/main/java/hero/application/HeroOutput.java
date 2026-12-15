package hero.application;

import java.util.List;
import java.util.Map;

public record HeroOutput(
        String id,
        String playerId,
        String name,
        String species,
        String heroClass,
        int level,
        int experience,
        Map<String, Ability> abilities,
        int armorClass,
        int currentHitPoints,
        int maxHitPoints,
        Item weapon,
        Item armor,
        List<Item> inventory) {

    public record Ability(int score, int modifier) {
    }

    public record Item(String id, String name) {
    }
}

package hero.api;

import java.util.List;
import java.util.Map;

public record HeroResponse(
        String id,
        String playerId,
        String name,
        String species,
        String heroClass,
        int level,
        int experience,
        Map<String, Ability> abilities,
        HitPoints hitPoints,
        Item weapon,
        Item armor,
        List<Item> inventory) {

    public record Ability(int score, int modifier) {
    }

    public record HitPoints(int current, int max) {
    }

    public record Item(String id, String name) {
    }
}

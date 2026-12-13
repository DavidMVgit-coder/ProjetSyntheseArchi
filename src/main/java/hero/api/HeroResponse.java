package hero.api;

import java.util.List;
import java.util.Map;

public record HeroResponse(
        String id,
        String name,
        String species,
        String heroClass,
        int level,
        int experience,
        int currentHitPoints,
        int maxHitPoints,
        int currentMana,
        int maxMana,
        String weaponId,
        String armorId,
        List<String> inventory,
        Map<String, Integer> characteristics) {
}
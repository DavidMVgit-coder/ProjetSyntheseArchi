package hero.application;

import java.util.List;
import java.util.Map;

public record HeroOutput(
        String id,
        String name,
        String species,
        String heroClass,
        int level,
        int experience,
        int armorClass,
        int currentHitPoints,
        int maxHitPoints,
        int currentMana,
        int maxMana,
        String weaponId,
        String armorId,
        List<String> inventory,
        Map<String, Integer> characteristics) {
}
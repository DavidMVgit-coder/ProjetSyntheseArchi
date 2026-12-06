package hero.api;

import java.util.List;

public record HeroResponse(
        String id,
        String name,
        String species,
        String heroClass,
        int level,
        int currentHitPoints,
        int maxHitPoints,
        int currentMana,
        int maxMana,
        String weaponId,
        String armorId,
        List<String> inventory) {
}

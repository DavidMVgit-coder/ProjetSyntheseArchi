package hero.application;
import java.util.*;
import java.util.List;

public record HeroOutput(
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
        Map<String, Integer> characteristics;
}

package hero.application;
import java.util.*;
import java.util.List;

public record HeroOutput(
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
        int armorClass,
        Map<String, Integer> characteristics,
        String weaponId,
        String armorId,
        List<String> inventory) {
}

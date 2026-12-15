package hero.domain;

import java.util.Map;
import java.util.Set;

public final class EquipmentRules {

    private static final Map<HeroClass, Set<String>> ALLOWED = Map.of(
            HeroClass.WARRIOR, Set.of("longsword", "axe", "mace", "dagger", "staff", "leather-armor", "chain-mail"),
            HeroClass.RANGER, Set.of("bow", "dagger", "longsword", "leather-armor"));

    private EquipmentRules() {
    }

    public static boolean canUse(HeroClass heroClass, String equipmentId) {
        return ALLOWED.getOrDefault(heroClass, Set.of()).contains(equipmentId);
    }
}

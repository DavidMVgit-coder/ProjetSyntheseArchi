package game.application.port;

import java.util.Optional;
import java.util.UUID;

public interface HeroCombatStatsProvider {

    Optional<CombatStats> findById(UUID heroId);

    record CombatStats(Optional<UUID> ownerId, Optional<String> weaponId, int strengthModifier,
                       int dexterityModifier, int armorClass) {
    }
}

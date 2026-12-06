package game.application.port;

import java.util.Optional;
import java.util.UUID;

public interface HeroStatsProvider {

    Optional<HeroStats> findById(UUID heroId);
}

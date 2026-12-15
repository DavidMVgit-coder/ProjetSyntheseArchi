package hero.application.port;

import java.util.Optional;
import java.util.UUID;

public interface OngoingGameHealing {

    Optional<Result> heal(UUID heroId, int healing);

    record Result(int healed, int currentHitPoints, int maxHitPoints) {
    }
}

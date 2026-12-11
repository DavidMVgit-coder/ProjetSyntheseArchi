package hero.application.port;

import java.util.UUID;

public interface CombatStatus {

    boolean isEliminatedFromOngoingGame(UUID heroId);
}

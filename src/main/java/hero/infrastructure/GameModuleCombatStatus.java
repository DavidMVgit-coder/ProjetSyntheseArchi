package hero.infrastructure;

import game.application.checkElimination.CheckHeroEliminationUseCase;
import hero.application.port.CombatStatus;

import java.util.Objects;
import java.util.UUID;

public class GameModuleCombatStatus implements CombatStatus {

    private final CheckHeroEliminationUseCase checkHeroEliminationUseCase;

    public GameModuleCombatStatus(CheckHeroEliminationUseCase checkHeroEliminationUseCase) {
        this.checkHeroEliminationUseCase = Objects.requireNonNull(checkHeroEliminationUseCase);
    }

    @Override
    public boolean isEliminatedFromOngoingGame(UUID heroId) {
        return checkHeroEliminationUseCase.isEliminatedFromOngoingGame(heroId);
    }
}

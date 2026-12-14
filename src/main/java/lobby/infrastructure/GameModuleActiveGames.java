package lobby.infrastructure;

import game.application.checkHeroInGame.CheckHeroInGameUseCase;
import lobby.application.port.ActiveGames;

import java.util.Objects;
import java.util.UUID;

public class GameModuleActiveGames implements ActiveGames {

    private final CheckHeroInGameUseCase checkHeroInGameUseCase;

    public GameModuleActiveGames(CheckHeroInGameUseCase checkHeroInGameUseCase) {
        this.checkHeroInGameUseCase = Objects.requireNonNull(checkHeroInGameUseCase);
    }

    @Override
    public boolean isHeroInActiveGame(UUID heroId) {
        return checkHeroInGameUseCase.isInGameInProgress(heroId);
    }
}

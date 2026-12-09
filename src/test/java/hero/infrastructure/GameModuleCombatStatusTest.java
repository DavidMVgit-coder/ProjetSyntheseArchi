package hero.infrastructure;

import game.application.checkElimination.CheckHeroEliminationUseCase;
import game.domain.Game;
import game.domain.Participant;
import game.infrastructure.InMemoryGameRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;

class GameModuleCombatStatusTest {

    @Test
    void asksTheGameModuleWhetherTheHeroIsEliminated() {
        InMemoryGameRepository games = new InMemoryGameRepository();
        UUID heroId = UUID.randomUUID();
        games.create(new Game(games.nextId(), UUID.randomUUID(), List.of(
                Participant.withFullHealth(UUID.randomUUID(), heroId, "Thorin", 12),
                Participant.withFullHealth(UUID.randomUUID(), UUID.randomUUID(), "Aria", 11))));

        GameModuleCombatStatus combatStatus = new GameModuleCombatStatus(new CheckHeroEliminationUseCase(games));

        assertFalse(combatStatus.isEliminatedFromOngoingGame(heroId));
        assertFalse(combatStatus.isEliminatedFromOngoingGame(UUID.randomUUID()));
    }
}

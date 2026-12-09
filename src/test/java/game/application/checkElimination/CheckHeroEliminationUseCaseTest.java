package game.application.checkElimination;

import game.domain.Game;
import game.domain.Participant;
import game.infrastructure.InMemoryGameRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;

class CheckHeroEliminationUseCaseTest {

    private final InMemoryGameRepository repository = new InMemoryGameRepository();
    private final CheckHeroEliminationUseCase useCase = new CheckHeroEliminationUseCase(repository);

    @Test
    void aHeroStillStandingInAGameIsNotEliminated() {
        UUID heroId = UUID.randomUUID();
        repository.create(new Game(repository.nextId(), UUID.randomUUID(), List.of(
                Participant.withFullHealth(UUID.randomUUID(), heroId, "Aria", 11),
                Participant.withFullHealth(UUID.randomUUID(), UUID.randomUUID(), "Bram", 12))));

        assertFalse(useCase.isEliminatedFromOngoingGame(heroId));
    }

    @Test
    void aHeroOutsideAnyGameIsNotEliminated() {
        assertFalse(useCase.isEliminatedFromOngoingGame(UUID.randomUUID()));
    }
}

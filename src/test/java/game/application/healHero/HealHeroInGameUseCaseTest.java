package game.application.healHero;

import game.domain.Game;
import game.domain.Participant;
import game.infrastructure.InMemoryGameRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HealHeroInGameUseCaseTest {

    private final InMemoryGameRepository repository = new InMemoryGameRepository();
    private final HealHeroInGameUseCase useCase = new HealHeroInGameUseCase(repository);

    @Test
    void healsTheHeroInItsOngoingGameAndReportsItsHitPoints() {
        UUID heroId = UUID.randomUUID();
        Game game = gameWith(heroId);
        game.damage(heroId, 8);

        assertEquals(Optional.of(new HealHeroInGameUseCase.Output(6, 9, 11)), useCase.execute(heroId, 6));
        assertEquals(9, game.findParticipant(heroId).orElseThrow().getCurrentHitPoints());
    }

    @Test
    void aHeroOutsideAnyOngoingGameIsNotHealedHere() {
        UUID heroId = UUID.randomUUID();
        Game finished = gameWith(heroId);
        finished.damage(finished.getParticipants().get(1).getHeroId(), 99);

        assertEquals(Optional.empty(), useCase.execute(heroId, 6));
        assertEquals(Optional.empty(), useCase.execute(UUID.randomUUID(), 6));
    }

    private Game gameWith(UUID heroId) {
        Game game = new Game(repository.nextId(), UUID.randomUUID(), List.of(
                Participant.withFullHealth(UUID.randomUUID(), heroId, "Aria", 11),
                Participant.withFullHealth(UUID.randomUUID(), UUID.randomUUID(), "Bram", 12)));
        repository.create(game);
        return game;
    }
}

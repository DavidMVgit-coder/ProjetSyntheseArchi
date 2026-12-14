package game.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GamePlayersTest {

    @Test
    void aGameIsPlayedOnlyByThePlayersOfItsHeroes() {
        UUID aria = UUID.randomUUID();
        UUID bram = UUID.randomUUID();
        Game game = new Game(new GameId("g-1"), UUID.randomUUID(), List.of(
                Participant.withFullHealth(aria, UUID.randomUUID(), "Thorin", 12),
                Participant.withFullHealth(bram, UUID.randomUUID(), "Eldrin", 10)));

        assertTrue(game.isPlayedBy(aria));
        assertTrue(game.isPlayedBy(bram));
        assertFalse(game.isPlayedBy(UUID.randomUUID()));
    }
}

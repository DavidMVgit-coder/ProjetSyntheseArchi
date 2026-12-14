package player.infrastructure;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class InMemoryTokenServiceTest {

    private final InMemoryTokenService tokenService = new InMemoryTokenService();

    @Test
    void aTokenIdentifiesThePlayerItWasIssuedFor() {
        UUID playerId = UUID.randomUUID();

        String token = tokenService.issue(playerId);

        assertEquals(Optional.of(playerId), tokenService.verify(token));
    }

    @Test
    void eachLoginGetsADifferentToken() {
        UUID playerId = UUID.randomUUID();

        assertNotEquals(tokenService.issue(playerId), tokenService.issue(playerId));
    }

    @Test
    void anUnknownOrMissingTokenIdentifiesNobody() {
        assertEquals(Optional.empty(), tokenService.verify("pas-un-jeton"));
        assertEquals(Optional.empty(), tokenService.verify(null));
    }
}

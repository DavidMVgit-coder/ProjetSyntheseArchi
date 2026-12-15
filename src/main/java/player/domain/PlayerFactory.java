package player.domain;

import java.util.UUID;

public final class PlayerFactory {

    private PlayerFactory() {
    }

    public static Player create(Pseudonym pseudonym, Email email, PasswordHash passwordHash) {
        return new Player(UUID.randomUUID(), pseudonym, email, passwordHash);
    }
}

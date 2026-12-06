package lobby.domain;

import java.util.Objects;
import java.util.UUID;

public record Seat(UUID playerId, UUID heroId) {

    public Seat {
        Objects.requireNonNull(playerId, "L'identifiant du joueur est obligatoire.");
        Objects.requireNonNull(heroId, "L'identifiant du héros est obligatoire.");
    }
}

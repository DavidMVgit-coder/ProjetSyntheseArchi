package player.application.getPlayerProfile;

import player.application.PlayerNotFoundException;
import player.application.port.PlayerRepository;
import player.domain.Player;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class GetPlayerProfileUseCase {

    private final PlayerRepository repository;

    public GetPlayerProfileUseCase(PlayerRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public PlayerProfileOutput execute(String requestedPlayerId, UUID authenticatedPlayerId) {
        Objects.requireNonNull(authenticatedPlayerId, "Le joueur authentifié est obligatoire.");

        Player player = parse(requestedPlayerId).flatMap(repository::findById)
                .orElseThrow(() -> new PlayerNotFoundException(requestedPlayerId));
        if (!player.getId().equals(authenticatedPlayerId)) {
            throw new ProfileAccessForbiddenException();
        }
        return new PlayerProfileOutput(
                player.getId(),
                player.getPseudonym().getValue(),
                player.getEmail().getValue());
    }

    private static Optional<UUID> parse(String playerId) {
        if (playerId == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(playerId));
        } catch (IllegalArgumentException notAnId) {
            return Optional.empty();
        }
    }
}

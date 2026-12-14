package lobby.application.port;
import java.util.Optional;
import java.util.UUID;

public record HeroSummary(UUID id, String name, Optional<UUID> ownerId) {
}

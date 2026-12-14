package player.infrastructure;

import player.application.port.TokenService;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryTokenService implements TokenService {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();
    private final Map<String, UUID> playerIdsByToken = new ConcurrentHashMap<>();

    @Override
    public String issue(UUID playerId) {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        playerIdsByToken.put(token, playerId);
        return token;
    }

    @Override
    public Optional<UUID> verify(String token) {
        return token == null ? Optional.empty() : Optional.ofNullable(playerIdsByToken.get(token));
    }
}

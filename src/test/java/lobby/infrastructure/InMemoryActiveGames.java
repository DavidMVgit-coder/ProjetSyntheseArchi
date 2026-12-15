package lobby.infrastructure;

import lobby.application.port.ActiveGames;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class InMemoryActiveGames implements ActiveGames {

    private final Set<UUID> heroesInGame = new HashSet<>();

    public synchronized void add(UUID heroId) {
        heroesInGame.add(heroId);
    }

    @Override
    public synchronized boolean isHeroInActiveGame(UUID heroId) {
        return heroesInGame.contains(heroId);
    }
}

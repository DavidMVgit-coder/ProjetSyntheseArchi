package lobby.api;

import lobby.application.port.StartedGame;

import java.util.List;
import java.util.UUID;

public record StartedGameResponse(String id, UUID lobbyId, String mode, String state, UUID winnerHeroId,
                                  List<HeroInGame> heroes) {

    public record HeroInGame(UUID id, String name, UUID playerId, int level, HitPoints hitPoints) {
    }

    public record HitPoints(int current, int max) {
    }

    public static StartedGameResponse from(StartedGame game) {
        List<HeroInGame> heroes = game.heroes().stream()
                .map(hero -> new HeroInGame(
                        hero.id(),
                        hero.name(),
                        hero.playerId(),
                        hero.level(),
                        new HitPoints(hero.currentHitPoints(), hero.maxHitPoints())))
                .toList();
        return new StartedGameResponse(game.id(), game.lobbyId(), game.mode(), game.state(),
                game.winnerHeroId(), heroes);
    }
}

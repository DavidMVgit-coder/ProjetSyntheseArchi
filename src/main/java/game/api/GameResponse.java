package game.api;

import game.application.getGame.GameDetails;

import java.util.List;
import java.util.UUID;

public record GameResponse(String id, UUID lobbyId, String mode, String state, UUID winnerHeroId,
                           List<HeroInGame> heroes) {

    public record HeroInGame(UUID id, String name, UUID playerId, int level, HitPoints hitPoints) {
    }

    public record HitPoints(int current, int max) {
    }

    public static GameResponse from(GameDetails game) {
        List<HeroInGame> heroes = game.heroes().stream()
                .map(hero -> new HeroInGame(
                        hero.id(),
                        hero.name(),
                        hero.playerId(),
                        hero.level(),
                        new HitPoints(hero.currentHitPoints(), hero.maxHitPoints())))
                .toList();
        return new GameResponse(game.id(), game.lobbyId(), game.mode(), game.state(), game.winnerHeroId(), heroes);
    }
}

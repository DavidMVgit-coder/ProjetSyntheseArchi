package game.api;

import game.application.attackHero.AttackHeroUseCase;

import java.util.UUID;

public record AttackResponse(UUID attackerId, UUID targetId, int roll, int attackTotal, int targetArmorClass,
                             String outcome, int damage, HitPoints targetHitPoints, boolean targetDefeated,
                             int experienceGained, Item itemGained, String gameState) {

    public record HitPoints(int current, int max) {
    }

    public record Item(String id, String name) {
    }

    public static AttackResponse from(AttackHeroUseCase.Output output) {
        return new AttackResponse(output.attackerId(), output.targetId(), output.roll(), output.attackTotal(),
                output.targetArmorClass(), output.outcome(), output.damage(),
                new HitPoints(output.targetCurrentHitPoints(), output.targetMaxHitPoints()),
                output.targetDefeated(), output.experienceGained(),
                output.itemGained().map(item -> new Item(item.id(), item.name())).orElse(null),
                output.gameState());
    }
}

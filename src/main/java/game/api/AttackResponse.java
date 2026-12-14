package game.api;

import game.application.attackHero.AttackHeroUseCase;

public record AttackResponse(boolean hit, boolean critical, int damage, int targetCurrentHitPoints, String gameState) {

    public static AttackResponse from(AttackHeroUseCase.Output output) {
        return new AttackResponse(output.hit(), output.critical(), output.damage(), output.targetCurrentHitPoints(),
                output.gameState());
    }
}

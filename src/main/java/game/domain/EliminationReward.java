package game.domain;

public record EliminationReward(int experienceGained, int hitPointsGained, boolean potionAdded) {

    public static final EliminationReward NONE = new EliminationReward(0, 0, false);
}

package game.domain;

import java.util.Optional;

public record EliminationReward(int experienceGained, int hitPointsGained, Optional<Item> itemGained) {

    public static final EliminationReward NONE = new EliminationReward(0, 0, Optional.empty());

    public record Item(String id, String name) {
    }
}

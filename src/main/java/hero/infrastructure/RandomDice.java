package hero.infrastructure;

import hero.domain.Dice;

import java.util.concurrent.ThreadLocalRandom;

public class RandomDice implements Dice {

    @Override
    public int roll(int sides) {
        if (sides < 1) {
            throw new IllegalArgumentException("Un dé doit avoir au moins une face.");
        }
        return ThreadLocalRandom.current().nextInt(1, sides + 1);
    }
}

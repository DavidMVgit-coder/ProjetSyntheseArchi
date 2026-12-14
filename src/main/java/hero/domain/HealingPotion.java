package hero.domain;

public final class HealingPotion {

    private static final int DICE_COUNT = 2;
    private static final int DICE_SIDES = 4;
    private static final int BONUS = 2;

    private HealingPotion() {
    }

    public static int rollHealing(Dice dice) {
        int total = BONUS;
        for (int i = 0; i < DICE_COUNT; i++) {
            int roll = dice.roll(DICE_SIDES);
            if (roll < 1 || roll > DICE_SIDES) {
                throw new IllegalStateException("Un dé à " + DICE_SIDES + " faces a donné " + roll + ".");
            }
            total += roll;
        }
        return total;
    }
}

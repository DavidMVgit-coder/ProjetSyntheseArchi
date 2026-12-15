package hero.domain;

public enum Characteristic {
    STRENGTH,
    DEXTERITY,
    CONSTITUTION,
    INTELLIGENCE,
    WISDOM,
    CHARISMA;

    public static final int MIN_CREATION_VALUE = 3;
    public static final int MAX_CREATION_VALUE = 18;
    public static final int ABSOLUTE_MAX_VALUE = 20;

    private static final int MODIFIER_NEUTRAL_VALUE = 10;
    private static final int VALUE_POINTS_PER_MODIFIER = 2;

    public static int calculateModifier(int value) {
        return Math.floorDiv(value - MODIFIER_NEUTRAL_VALUE, VALUE_POINTS_PER_MODIFIER);
    }
}

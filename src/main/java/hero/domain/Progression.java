package hero.domain;

import java.util.Objects;

public final class Progression {

    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 5;
    public static final int EXPERIENCE_PER_ELIMINATION = 300;

    private static final int[] XP_REQUIRED_PER_LEVEL = {0, 300, 900, 2700, 6500};

    private final int level;
    private final int experience;

    public Progression() {
        this(MIN_LEVEL, 0);
    }

    private Progression(int level, int experience) {
        this.level = level;
        this.experience = experience;
    }

    public Progression gainExperience(int experiencePoints) {
        if (experiencePoints < 0) {
            throw new IllegalArgumentException("L'expérience gagnée ne peut pas être négative.");
        }

        int newExperience = (int) Math.min(Integer.MAX_VALUE, (long) experience + experiencePoints);
        return new Progression(levelForExperience(newExperience), newExperience);
    }

    private static int levelForExperience(int experience) {
        int level = MIN_LEVEL;
        for (int candidate = MIN_LEVEL + 1; candidate <= MAX_LEVEL; candidate++) {
            if (experience >= XP_REQUIRED_PER_LEVEL[candidate - 1]) {
                level = candidate;
            }
        }
        return level;
    }

    public int getLevel() {
        return level;
    }

    public int getExperience() {
        return experience;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Progression that && level == that.level && experience == that.experience;
    }

    @Override
    public int hashCode() {
        return Objects.hash(level, experience);
    }
}

package hero.domain;

import java.util.Objects;
import java.util.UUID;

public class Hero {

    private static final int MIN_HP_GAIN_PER_LEVEL = 1;
    private static final int LEVEL_UP_BASE_HP_DIVISOR = 2;

    private final UUID heroId;
    private final HeroName name;
    private final Species species;
    private final HeroClass heroClass;
    private final CharacteristicSet characteristics;
    private HealthPoints healthPoints;
    private ManaPoints manaPoints;
    private Progression progression;

    public Hero(HeroName name, Species species, HeroClass heroClass, CharacteristicSet characteristics,
                HealthPoints healthPoints, ManaPoints manaPoints, Progression progression)
    {
        this.heroId = UUID.randomUUID();
        this.name = Objects.requireNonNull(name);
        this.species = Objects.requireNonNull(species);
        this.heroClass = Objects.requireNonNull(heroClass);
        this.characteristics = Objects.requireNonNull(characteristics);
        this.healthPoints = Objects.requireNonNull(healthPoints);
        this.manaPoints = Objects.requireNonNull(manaPoints);
        this.progression = Objects.requireNonNull(progression);
    }

    public void takeDamage(int damage) {
        healthPoints = healthPoints.takeDamage(damage);
    }

    public void heal(int amount) {
        healthPoints = healthPoints.heal(amount);
    }

    public boolean isUnconscious() {
        return healthPoints.isUnconscious();
    }

    public boolean canCastSpell(int manaCost) {
        return manaPoints.canCast(manaCost);
    }

    public void consumeMana(int manaCost) {
        manaPoints = manaPoints.consume(manaCost);
    }

    public void regenerateMana(int amount) {
        manaPoints = manaPoints.regenerate(amount);
    }

    public void rest() {
        healthPoints = healthPoints.restoreFully();
        manaPoints = manaPoints.restoreFully();
    }

    public void gainExperience(int experiencePoints) {
        Progression previous = progression;
        progression = progression.gainExperience(experiencePoints);
        int levelsGained = progression.getLevel() - previous.getLevel();

        healthPoints = healthPoints.increaseMaximum(levelsGained * calculateHpGainPerLevel());
    }

    private int calculateHpGainPerLevel() {
        int constitutionModifier = characteristics.getModifier(Characteristic.CONSTITUTION);

        return Math.max(MIN_HP_GAIN_PER_LEVEL,
                (heroClass.getBaseHp() / LEVEL_UP_BASE_HP_DIVISOR) + constitutionModifier);
    }

    public UUID getHeroId() {
        return heroId;
    }

    public HeroName getName() {
        return name;
    }

    public Species getSpecies() {
        return species;
    }

    public HeroClass getHeroClass() {
        return heroClass;
    }

    public CharacteristicSet getCharacteristics() {
        return characteristics;
    }

    public HealthPoints getHealthPoints() {
        return healthPoints;
    }

    public ManaPoints getManaPoints() {
        return manaPoints;
    }

    public Progression getProgression() {
        return progression;
    }

    @Override
    public String toString() {
        return name + " (Niveau " + progression.getLevel() + " " + heroClass + " " + species + ") — "
                + healthPoints + ", " + manaPoints;
    }
}

package hero.domain;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class HeroFactory {

    private HeroFactory() {
    }

    public static Hero createHeroLevel1(HeroName name, Species species, HeroClass heroClass,
                                        Map<Characteristic, Integer> baseValues)
    {
        return createHeroLevel1(null, name, species, heroClass, baseValues);
    }

    public static Hero createHeroLevel1(UUID ownerId, HeroName name, Species species, HeroClass heroClass,
                                        Map<Characteristic, Integer> baseValues)
    {
        Objects.requireNonNull(species);
        Objects.requireNonNull(heroClass);

        CharacteristicSet characteristics = CharacteristicsFactory.create(baseValues, species);
        HealthPoints healthPoints = new HealthPoints(calculateMaxHpLevel1(heroClass, characteristics));
        ManaPoints manaPoints = new ManaPoints(heroClass.getMaxManaLevel1());
        Progression progression = new Progression();

        return new Hero(ownerId, name, species, heroClass, characteristics, healthPoints, manaPoints, progression);
    }

    private static int calculateMaxHpLevel1(HeroClass heroClass, CharacteristicSet characteristics) {
        int constitutionModifier = characteristics.getModifier(Characteristic.CONSTITUTION);

        return Math.max(HealthPoints.MIN_MAXIMUM, heroClass.getBaseHp() + constitutionModifier);
    }
}

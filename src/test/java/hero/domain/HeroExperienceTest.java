package hero.domain;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HeroExperienceTest {

    @Test
    void aFirstEliminationGivesThreeHundredExperiencePointsAndLevelTwo() {
        Hero thorin = thorin();

        ExperienceGain gain = thorin.rewardElimination();

        assertEquals(300, gain.experienceGained());
        assertEquals(1, gain.levelsGained());
        assertEquals(2, gain.newLevel());
        assertEquals(2, thorin.getProgression().getLevel());
        assertEquals(300, thorin.getProgression().getExperience());
    }

    @Test
    void levelingUpRaisesMaximumAndCurrentHitPointsByHalfTheBaseHitPointsPlusConstitution() {
        Hero thorin = thorin();
        assertEquals(15, thorin.getHealthPoints().getMaximum());

        ExperienceGain gain = thorin.rewardElimination();

        assertEquals(12 / 2 + 3, gain.hitPointsGained());
        assertEquals(24, thorin.getHealthPoints().getMaximum());
        assertEquals(24, thorin.getHealthPoints().getCurrent());
    }

    @Test
    void currentHitPointsRiseByTheSameAmountEvenWhenTheHeroIsWounded() {
        Hero thorin = thorin();
        thorin.takeDamage(10);
        assertEquals(5, thorin.getHealthPoints().getCurrent());

        thorin.rewardElimination();

        assertEquals(14, thorin.getHealthPoints().getCurrent());
        assertEquals(24, thorin.getHealthPoints().getMaximum());
    }

    @Test
    void experienceAddsUpAcrossEliminationsAndLevelsFollowTheThresholds() {
        Hero thorin = thorin();

        thorin.rewardElimination();
        assertEquals(2, thorin.getProgression().getLevel());

        thorin.rewardElimination();
        thorin.rewardElimination();
        assertEquals(900, thorin.getProgression().getExperience());
        assertEquals(3, thorin.getProgression().getLevel());
        assertEquals(15 + 2 * 9, thorin.getHealthPoints().getMaximum());
    }

    @Test
    void anEliminationWithoutLevelUpOnlyAddsExperience() {
        Hero thorin = thorin();
        thorin.rewardElimination();

        ExperienceGain gain = thorin.rewardElimination();

        assertEquals(0, gain.levelsGained());
        assertEquals(0, gain.hitPointsGained());
        assertEquals(24, thorin.getHealthPoints().getMaximum());
        assertEquals(600, thorin.getProgression().getExperience());
    }

    @Test
    void gainingSeveralLevelsAtOnceGrantsTheHitPointsOfEachLevel() {
        Hero thorin = thorin();

        ExperienceGain gain = thorin.gainExperience(900);

        assertEquals(2, gain.levelsGained());
        assertEquals(18, gain.hitPointsGained());
        assertEquals(15 + 18, thorin.getHealthPoints().getMaximum());
    }

    @Test
    void levelFiveIsTheMaximumButExperienceKeepsAccumulating() {
        Hero thorin = thorin();
        thorin.gainExperience(6500);
        int maximumAtLevelFive = thorin.getHealthPoints().getMaximum();

        ExperienceGain gain = thorin.rewardElimination();

        assertEquals(5, thorin.getProgression().getLevel());
        assertEquals(6800, thorin.getProgression().getExperience());
        assertEquals(0, gain.levelsGained());
        assertEquals(maximumAtLevelFive, thorin.getHealthPoints().getMaximum());
        assertEquals(15 + 4 * 9, maximumAtLevelFive);
    }

    @Test
    void constitutionModifierIsComputedAfterTheSpeciesBonus() {
        Hero human = HeroFactory.createHeroLevel1(new HeroName("Bram"), Species.HUMAN, HeroClass.WARRIOR, values(10));

        ExperienceGain gain = human.rewardElimination();

        assertEquals(6, gain.hitPointsGained());
        assertEquals(12 + 6, human.getHealthPoints().getMaximum());
    }

    private static Hero thorin() {
        Map<Characteristic, Integer> values = values(10);
        values.put(Characteristic.STRENGTH, 15);
        values.put(Characteristic.CONSTITUTION, 14);
        values.put(Characteristic.INTELLIGENCE, 8);
        values.put(Characteristic.DEXTERITY, 12);
        return HeroFactory.createHeroLevel1(new HeroName("Thorin"), Species.DWARF, HeroClass.WARRIOR, values);
    }

    private static Map<Characteristic, Integer> values(int value) {
        Map<Characteristic, Integer> values = new EnumMap<>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            values.put(characteristic, value);
        }
        return values;
    }
}

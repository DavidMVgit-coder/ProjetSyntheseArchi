package game.domain;

import game.domain.WeaponAttack.Outcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.IntUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeaponAttackTest {

    @ParameterizedTest
    @CsvSource({"longsword, 8, 3", "axe, 10, 3", "mace, 6, 3", "dagger, 4, 2", "bow, 8, 2", "staff, 6, 3"})
    void eachWeaponUsesItsOwnDieAndAbilityModifier(String id, int dieSides, int expectedModifier) {
        WeaponAttack weapon = WeaponAttack.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Aucune arme ne correspond à l'identifiant '" + id + "'."));

        assertAttack(new WeaponAttack.Roll(10, 12 + expectedModifier, 10, Outcome.HIT, 4 + expectedModifier),
                weapon, 3, 2, 10,
                new DieRoll(20, 10), new DieRoll(dieSides, 4));
    }

    @Test
    void aNaturalOneMissesEvenWhenTheTotalWouldHit() {
        assertAttack(new WeaponAttack.Roll(1, 8, 8, Outcome.CRITICAL_MISS, 0), WeaponAttack.LONGSWORD, 5, 2, 8,
                new DieRoll(20, 1));
    }

    @Test
    void aMissRetainsTheRollAndArmorClassWithoutRollingDamage() {
        assertAttack(new WeaponAttack.Roll(7, 12, 13, Outcome.MISS, 0), WeaponAttack.LONGSWORD, 3, 2, 13,
                new DieRoll(20, 7));
    }

    @Test
    void aNaturalTwentyHitsAndDoublesOnlyTheDice() {
        assertAttack(new WeaponAttack.Roll(20, 25, 30, Outcome.CRITICAL_HIT, 15), WeaponAttack.LONGSWORD, 3, 2, 30,
                new DieRoll(20, 20), new DieRoll(8, 5), new DieRoll(8, 7));
    }

    @Test
    void aCriticalHitWithFistsRollsTwoFourSidedDiceAndAddsStrengthOnce() {
        assertAttack(new WeaponAttack.Roll(20, 25, 30, Outcome.CRITICAL_HIT, 9), WeaponAttack.FISTS, 3, 1, 30,
                new DieRoll(20, 20), new DieRoll(4, 2), new DieRoll(4, 4));
    }

    @Test
    void aNaturalOneWithFistsMissesWithoutRollingDamage() {
        assertAttack(new WeaponAttack.Roll(1, 8, 8, Outcome.CRITICAL_MISS, 0), WeaponAttack.FISTS, 5, 1, 8,
                new DieRoll(20, 1));
    }

    @Test
    void aHitCannotDealNegativeDamage() {
        assertAttack(new WeaponAttack.Roll(18, 17, 10, Outcome.HIT, 0), WeaponAttack.DAGGER, 3, -3, 10,
                new DieRoll(20, 18), new DieRoll(4, 1));
    }

    private static void assertAttack(WeaponAttack.Roll expected, WeaponAttack weapon, int strengthModifier,
            int dexterityModifier, int armorClass, DieRoll... rolls) {
        var remaining = List.of(rolls).iterator();
        IntUnaryOperator dice = sides -> {
            assertTrue(remaining.hasNext(), "Un dé a été lancé alors qu'aucun jet n'était prévu.");
            DieRoll next = remaining.next();
            assertEquals(next.sides(), sides);
            return next.result();
        };

        assertEquals(expected, weapon.roll(dice, strengthModifier, dexterityModifier, armorClass));
        assertFalse(remaining.hasNext(), "Un jet de dé prévu n'a pas été effectué.");
    }

    private record DieRoll(int sides, int result) {
    }
}

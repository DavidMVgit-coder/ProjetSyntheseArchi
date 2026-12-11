package game.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.function.IntUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class WeaponAttackTest {

    @ParameterizedTest
    @CsvSource({"longsword, 8, 3", "axe, 10, 3", "mace, 6, 3", "dagger, 4, 2", "bow, 8, 2", "staff, 6, 3"})
    void eachWeaponUsesItsOwnDieAndAbilityModifier(String id, int dieSides, int expectedModifier) {
        IntUnaryOperator dice = mock(IntUnaryOperator.class);
        when(dice.applyAsInt(20)).thenReturn(10);
        when(dice.applyAsInt(dieSides)).thenReturn(4);

        WeaponAttack.Roll result = WeaponAttack.findById(id).orElseThrow().roll(dice, 3, 2, 10);

        assertEquals(new WeaponAttack.Roll(true, false, 4 + expectedModifier), result);
        verify(dice).applyAsInt(dieSides);
    }

    @Test
    void aNaturalOneMissesEvenWhenTheTotalWouldHit() {
        IntUnaryOperator dice = mock(IntUnaryOperator.class);
        when(dice.applyAsInt(20)).thenReturn(1);

        assertEquals(new WeaponAttack.Roll(false, false, 0), WeaponAttack.LONGSWORD.roll(dice, 5, 2, 8));
        verify(dice).applyAsInt(20);
        verifyNoMoreInteractions(dice);
    }

    @Test
    void aNaturalTwentyHitsAndDoublesOnlyTheDice() {
        IntUnaryOperator dice = mock(IntUnaryOperator.class);
        when(dice.applyAsInt(20)).thenReturn(20);
        when(dice.applyAsInt(8)).thenReturn(5, 7);

        assertEquals(new WeaponAttack.Roll(true, true, 15), WeaponAttack.LONGSWORD.roll(dice, 3, 2, 30));
    }

    @Test
    void aHitCannotDealNegativeDamage() {
        IntUnaryOperator dice = mock(IntUnaryOperator.class);
        when(dice.applyAsInt(20)).thenReturn(18);
        when(dice.applyAsInt(4)).thenReturn(1);

        assertEquals(new WeaponAttack.Roll(true, false, 0), WeaponAttack.DAGGER.roll(dice, 3, -3, 10));
    }
}

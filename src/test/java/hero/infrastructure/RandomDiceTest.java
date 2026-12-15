package hero.infrastructure;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RandomDiceTest {

    private final RandomDice dice = new RandomDice();

    @Test
    void aFourSidedDieRollsEveryValueFromOneToFour() {
        Set<Integer> results = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            results.add(dice.roll(4));
        }

        assertEquals(Set.of(1, 2, 3, 4), results);
    }

    @Test
    void aDieNeedsAtLeastOneSide() {
        assertThrows(IllegalArgumentException.class, () -> dice.roll(0));
    }
}

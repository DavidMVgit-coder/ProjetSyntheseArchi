package hero.domain;

import hero.domain.exception.ItemNotInInventoryException;
import hero.domain.exception.ItemNotUsableException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HeroUseItemTest {

    private static final Equipment POTION = new Equipment("healing-potion", "Potion de soin", EquipmentType.POTION);
    private static final Equipment DAGGER = new Equipment("dagger", "Dague", EquipmentType.WEAPON);
    private static final Equipment LEATHER = new Equipment("leather-armor", "Armure de cuir", EquipmentType.ARMOR);

    @Test
    void aPotionHealsTwoD4PlusTwo() {
        Hero warrior = warrior();
        warrior.addToInventory("healing-potion");
        warrior.takeDamage(10);

        int healed = drink(warrior, POTION, dice(1, 3));

        assertEquals(6, healed);
        assertEquals(8, warrior.getHealthPoints().getCurrent());
    }

    @Test
    void thePotionRollsTwoFourSidedDice() {
        Hero warrior = warrior();
        warrior.addToInventory("healing-potion");
        warrior.takeDamage(11);
        List<Integer> rolledSides = new ArrayList<>();

        drink(warrior, POTION, sides -> {
            rolledSides.add(sides);
            return 1;
        });

        assertEquals(List.of(4, 4), rolledSides);
    }

    @Test
    void theHealingRangesFromFourToTen() {
        Hero lowRoll = warrior();
        lowRoll.addToInventory("healing-potion");
        lowRoll.takeDamage(11);
        Hero highRoll = warrior();
        highRoll.addToInventory("healing-potion");
        highRoll.takeDamage(11);

        assertEquals(4, drink(lowRoll, POTION, dice(1, 1)));
        assertEquals(10, drink(highRoll, POTION, dice(4, 4)));
    }

    @Test
    void theHealingNeverExceedsTheMaximumAndTheSurplusIsLost() {
        Hero warrior = warrior();
        warrior.addToInventory("healing-potion");
        warrior.takeDamage(3);

        int healed = drink(warrior, POTION, dice(4, 4));

        assertEquals(3, healed);
        assertEquals(warrior.getHealthPoints().getMaximum(), warrior.getHealthPoints().getCurrent());
    }

    @Test
    void thePotionIsConsumedEvenWhenTheHeroIsAtFullHealth() {
        Hero warrior = warrior();
        warrior.addToInventory("healing-potion");

        int healed = drink(warrior, POTION, dice(2, 2));

        assertEquals(0, healed);
        assertEquals(List.of(), warrior.getInventory());
    }

    @Test
    void onlyOnePotionIsConsumed() {
        Hero warrior = warrior();
        warrior.addToInventory("healing-potion");
        warrior.addToInventory("dagger");
        warrior.addToInventory("healing-potion");

        drink(warrior, POTION, dice(2, 2));

        assertEquals(List.of("dagger", "healing-potion"), warrior.getInventory());
    }

    @Test
    void aSinglePotionCannotBeDrunkTwiceBySimultaneousRequests() {
        Hero warrior = warrior();
        warrior.addToInventory("healing-potion");
        warrior.takeDamage(11);
        AtomicInteger drunk = new AtomicInteger();

        IntStream.range(0, 200).parallel().forEach(i -> {
            try {
                drink(warrior, POTION, sides -> 1);
                drunk.incrementAndGet();
            } catch (ItemNotInInventoryException alreadyDrunk) {
                // une autre requête a déjà bu la potion
            }
        });

        assertEquals(1, drunk.get());
        assertEquals(5, warrior.getHealthPoints().getCurrent());
    }

    @Test
    void aHeroCannotDrinkAPotionTheyDoNotOwn() {
        Hero warrior = warrior();
        warrior.takeDamage(5);

        assertThrows(ItemNotInInventoryException.class, () -> drink(warrior, POTION, dice(2, 2)));
        assertEquals(7, warrior.getHealthPoints().getCurrent());
    }

    @Test
    void aWeaponIsNotUsable() {
        Hero warrior = warrior();
        warrior.addToInventory("dagger");

        assertThrows(ItemNotUsableException.class, () -> drink(warrior, DAGGER, dice(2, 2)));
        assertEquals(List.of("dagger"), warrior.getInventory());
    }

    @Test
    void anArmorIsNotUsable() {
        Hero warrior = warrior();
        warrior.addToInventory("leather-armor");

        assertThrows(ItemNotUsableException.class, () -> drink(warrior, LEATHER, dice(2, 2)));
        assertEquals(List.of("leather-armor"), warrior.getInventory());
    }

    @Test
    void aDieOutsideItsRangeIsRejected() {
        Hero warrior = warrior();
        warrior.addToInventory("healing-potion");

        assertThrows(IllegalStateException.class, () -> drink(warrior, POTION, dice(5, 1)));
        assertEquals(List.of("healing-potion"), warrior.getInventory());
    }

    private static Dice dice(Integer... rolls) {
        Iterator<Integer> results = List.of(rolls).iterator();
        return sides -> results.next();
    }

    private static Hero warrior() {
        Map<Characteristic, Integer> values = new EnumMap<>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            values.put(characteristic, 10);
        }
        return HeroFactory.createHeroLevel1(new HeroName("Thorin"), Species.HUMAN, HeroClass.WARRIOR, values);
    }

    private static int drink(Hero hero, Equipment item, Dice dice) {
        return hero.heal(hero.drinkPotion(item, dice));
    }
}

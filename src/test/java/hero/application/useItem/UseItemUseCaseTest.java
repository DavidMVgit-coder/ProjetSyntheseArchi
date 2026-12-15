package hero.application.useItem;

import hero.application.EquipmentNotFoundException;
import hero.application.HeroAccessDeniedException;
import hero.application.HeroNotFoundException;
import hero.application.HeroOutOfCombatException;
import hero.application.port.OngoingGameHealing;
import hero.domain.Characteristic;
import hero.domain.Hero;
import hero.domain.HeroClass;
import hero.domain.HeroFactory;
import hero.domain.HeroName;
import hero.domain.Species;
import hero.domain.exception.ItemNotInInventoryException;
import hero.domain.exception.ItemNotUsableException;
import hero.infrastructure.InMemoryEquipmentCatalog;
import hero.infrastructure.InMemoryHeroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UseItemUseCaseTest {

    private final UUID aria = UUID.randomUUID();
    private final UUID bram = UUID.randomUUID();
    private final Set<UUID> eliminatedHeroes = new HashSet<>();

    private final InMemoryHeroRepository heroRepository = new InMemoryHeroRepository();

    private UseItemUseCase useCase;
    private Hero thorin;

    @BeforeEach
    void setUp() {
        useCase = new UseItemUseCase(heroRepository, new InMemoryEquipmentCatalog(),
                eliminatedHeroes::contains, (heroId, healing) -> Optional.empty(), sides -> 2);

        thorin = HeroFactory.createHeroLevel1(aria, new HeroName("Thorin"), Species.HUMAN, HeroClass.WARRIOR, values());
        thorin.addToInventory("healing-potion");
        thorin.addToInventory("dagger");
        thorin.takeDamage(8);
        heroRepository.create(thorin);
    }

    @Test
    void theOwnerDrinksAPotionAndLearnsHowMuchWasHealed() {
        UseItemOutput output = useCase.execute(thorin.getHeroId(), "healing-potion", aria);

        assertEquals(new UseItemOutput("healing-potion", 6, 10, 12), output);
        assertEquals(List.of("dagger"), thorin.getInventory());
    }

    @Test
    void inAnOngoingGameThePotionHealsTheHitPointsOfTheGame() {
        List<Integer> healingSentToTheGame = new ArrayList<>();
        UseItemUseCase inGame = new UseItemUseCase(heroRepository, new InMemoryEquipmentCatalog(),
                eliminatedHeroes::contains, (heroId, healing) -> {
                    healingSentToTheGame.add(healing);
                    return Optional.of(new OngoingGameHealing.Result(3, 15, 15));
                }, sides -> 2);

        UseItemOutput output = inGame.execute(thorin.getHeroId(), "healing-potion", aria);

        assertEquals(List.of(6), healingSentToTheGame);
        assertEquals(new UseItemOutput("healing-potion", 3, 15, 15), output);
        assertEquals(4, thorin.getHealthPoints().getCurrent());
        assertEquals(List.of("dagger"), thorin.getInventory());
    }

    @Test
    void theReportedHealingIsWhatWasReallyRecovered() {
        thorin.heal(6);

        UseItemOutput output = useCase.execute(thorin.getHeroId(), "healing-potion", aria);

        assertEquals(2, output.healed());
        assertEquals(12, output.currentHitPoints());
    }

    @Test
    void aHeroStillStandingInAGameCanDrinkAPotion() {
        eliminatedHeroes.add(UUID.randomUUID());

        UseItemOutput output = useCase.execute(thorin.getHeroId(), "healing-potion", aria);

        assertEquals(6, output.healed());
    }

    @Test
    void aHeroEliminatedFromAnOngoingGameCannotDrinkAPotion() {
        eliminatedHeroes.add(thorin.getHeroId());

        assertThrows(HeroOutOfCombatException.class,
                () -> useCase.execute(thorin.getHeroId(), "healing-potion", aria));
        assertEquals(List.of("healing-potion", "dagger"), thorin.getInventory());
        assertEquals(4, thorin.getHealthPoints().getCurrent());
    }

    @Test
    void anotherPlayerCannotUseTheHerosItems() {
        assertThrows(HeroAccessDeniedException.class,
                () -> useCase.execute(thorin.getHeroId(), "healing-potion", bram));
    }

    @Test
    void anUnknownHeroIsRefused() {
        assertThrows(HeroNotFoundException.class,
                () -> useCase.execute(UUID.randomUUID(), "healing-potion", aria));
    }

    @Test
    void anEquipmentMissingFromTheCatalogIsRefused() {
        assertThrows(EquipmentNotFoundException.class,
                () -> useCase.execute(thorin.getHeroId(), "elixir", aria));
    }

    @Test
    void aPotionNotInTheInventoryIsRefused() {
        useCase.execute(thorin.getHeroId(), "healing-potion", aria);

        assertThrows(ItemNotInInventoryException.class,
                () -> useCase.execute(thorin.getHeroId(), "healing-potion", aria));
    }

    @Test
    void aWeaponIsNotUsable() {
        assertThrows(ItemNotUsableException.class,
                () -> useCase.execute(thorin.getHeroId(), "dagger", aria));
    }

    private static Map<Characteristic, Integer> values() {
        Map<Characteristic, Integer> values = new EnumMap<>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            values.put(characteristic, 10);
        }
        return values;
    }
}

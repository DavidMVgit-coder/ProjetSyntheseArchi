package hero.application.unequipHero;

import hero.application.HeroAccessDeniedException;
import hero.application.HeroOutput;
import hero.application.createHero.CreateHeroCommand;
import hero.application.createHero.CreateHeroUseCase;
import hero.application.getHero.HeroNotFoundException;
import hero.application.useItem.HeroOutOfCombatException;
import hero.infrastructure.InMemoryEquipmentCatalog;
import hero.infrastructure.InMemoryHeroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UnequipHeroUseCaseTest {

    private final UUID owner = UUID.randomUUID();
    private final InMemoryHeroRepository heroes = new InMemoryHeroRepository();
    private final UnequipHeroUseCase useCase = new UnequipHeroUseCase(heroes, id -> false, new InMemoryEquipmentCatalog());
    private HeroOutput initialHero;
    private UUID heroId;

    @BeforeEach
    void createEquippedHero() {
        CreateHeroUseCase createHero = new CreateHeroUseCase(heroes, new InMemoryEquipmentCatalog());
        initialHero = createHero.execute(new CreateHeroCommand("Thorin", "DWARF", "WARRIOR",
                15, 14, 12, 10, 10, 10), owner);
        heroId = UUID.fromString(initialHero.id());
    }

    @Test
    void theOwnerCanUnequipTheWeaponTwice() {
        HeroOutput output = useCase.unequipWeapon(heroId, owner);

        assertNull(output.weapon());
        assertEquals(initialHero.armor(), output.armor());
        assertEquals(initialHero.inventory(), output.inventory());
        assertEquals(output, useCase.unequipWeapon(heroId, owner));
    }

    @Test
    void theOwnerCanUnequipTheArmorTwice() {
        HeroOutput output = useCase.unequipArmor(heroId, owner);

        assertNull(output.armor());
        assertEquals(12, output.armorClass());
        assertEquals(initialHero.weapon(), output.weapon());
        assertEquals(initialHero.inventory(), output.inventory());
        assertEquals(output, useCase.unequipArmor(heroId, owner));
    }

    @Test
    void anUnknownHeroIsRefused() {
        assertThrows(HeroNotFoundException.class, () -> useCase.unequipArmor(UUID.randomUUID(), owner));
    }

    @Test
    void anotherPlayerCannotUnequipTheHero() {
        assertThrows(HeroAccessDeniedException.class, () -> useCase.unequipWeapon(heroId, UUID.randomUUID()));
        assertEquals(initialHero.weapon().id(), heroes.fetchById(heroId).orElseThrow().getWeaponId().orElseThrow());
    }

    @Test
    void anEliminatedHeroKeepsTheirEquipmentUntilTheGameEnds() {
        UnequipHeroUseCase inGame = new UnequipHeroUseCase(heroes, heroId::equals, new InMemoryEquipmentCatalog());

        assertThrows(HeroOutOfCombatException.class, () -> inGame.unequipArmor(heroId, owner));
        assertEquals(initialHero.armor().id(), heroes.fetchById(heroId).orElseThrow().getArmorId().orElseThrow());
    }
}

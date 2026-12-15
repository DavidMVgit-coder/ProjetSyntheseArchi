package hero.application.equipHero;

import hero.application.EquipmentNotFoundException;
import hero.application.HeroAccessDeniedException;
import hero.application.HeroNotFoundException;
import hero.application.HeroOutput;
import hero.domain.Characteristic;
import hero.domain.Hero;
import hero.domain.HeroClass;
import hero.domain.HeroFactory;
import hero.domain.HeroName;
import hero.domain.Species;
import hero.infrastructure.InMemoryEquipmentCatalog;
import hero.infrastructure.InMemoryHeroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EquipHeroUseCaseTest {

    private final UUID aria = UUID.randomUUID();
    private final UUID bram = UUID.randomUUID();

    private InMemoryHeroRepository heroRepository;
    private EquipHeroUseCase useCase;
    private Hero thorin;

    @BeforeEach
    void setUp() {
        heroRepository = new InMemoryHeroRepository();
        useCase = new EquipHeroUseCase(heroRepository, new InMemoryEquipmentCatalog());

        thorin = HeroFactory.createHeroLevel1(aria, new HeroName("Thorin"), Species.DWARF, HeroClass.WARRIOR, values());
        thorin.addToInventory("dagger");
        thorin.addToInventory("leather-armor");
        heroRepository.create(thorin);
    }

    @Test
    void theOwnerEquipsAWeapon() {
        HeroOutput output = useCase.equipWeapon(thorin.getHeroId(), "dagger", aria);

        assertEquals(new HeroOutput.Item("dagger", "Dague"), output.weapon());
        assertEquals(Optional.of("dagger"), thorin.getWeaponId());
    }

    @Test
    void theOwnerEquipsAnArmor() {
        HeroOutput output = useCase.equipArmor(thorin.getHeroId(), "leather-armor", aria);

        assertEquals(new HeroOutput.Item("leather-armor", "Armure de cuir"), output.armor());
    }

    @Test
    void anotherPlayerCannotEquipTheHero() {
        assertThrows(HeroAccessDeniedException.class,
                () -> useCase.equipWeapon(thorin.getHeroId(), "dagger", bram));
    }

    @Test
    void anUnknownHeroIsRefused() {
        assertThrows(HeroNotFoundException.class,
                () -> useCase.equipWeapon(UUID.randomUUID(), "dagger", aria));
    }

    @Test
    void anEquipmentMissingFromTheCatalogIsRefused() {
        assertThrows(EquipmentNotFoundException.class,
                () -> useCase.equipWeapon(thorin.getHeroId(), "laser-sword", aria));
    }

    private static Map<Characteristic, Integer> values() {
        Map<Characteristic, Integer> values = new EnumMap<>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            values.put(characteristic, 10);
        }
        return values;
    }
}

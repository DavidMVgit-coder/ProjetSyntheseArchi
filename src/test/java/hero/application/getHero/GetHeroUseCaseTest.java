package hero.application.getHero;

import hero.application.HeroAccessDeniedException;
import hero.application.HeroOutput;
import hero.domain.Characteristic;
import hero.domain.Hero;
import hero.domain.HeroClass;
import hero.domain.HeroFactory;
import hero.domain.HeroName;
import hero.domain.Species;
import hero.infrastructure.InMemoryHeroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GetHeroUseCaseTest {

    private static final UUID ALICE = UUID.fromString("8feadfd3-8280-4d70-8770-fc28c6641c22");
    private static final UUID BOB = UUID.fromString("a8bf2f4e-7551-4fb4-bddf-0ee2d921d101");

    private InMemoryHeroRepository repository;
    private GetHeroUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryHeroRepository();
        useCase = new GetHeroUseCase(repository);
    }

    @Test
    void returnsHeroSheetForItsOwner() {
        Hero thorin = HeroFactory.createHeroLevel1(ALICE, new HeroName("Thorin"), Species.DWARF, HeroClass.WARRIOR, stats());
        thorin.addToInventory("dagger");
        repository.create(thorin);

        HeroOutput output = useCase.execute(thorin.getHeroId().toString(), ALICE);

        assertEquals(thorin.getHeroId().toString(), output.id());
        assertEquals("Thorin", output.name());
        assertEquals("DWARF", output.species());
        assertEquals("WARRIOR", output.heroClass());
        assertEquals(1, output.level());
        assertEquals(0, output.experience());
        assertEquals(10, output.armorClass());
        assertEquals(6, output.characteristics().size());
    }

    @Test
    void throwsAccessDeniedWhenAnotherPlayerRequestsTheHero() {
        Hero thorin = HeroFactory.createHeroLevel1(ALICE, new HeroName("Thorin"), Species.DWARF, HeroClass.WARRIOR, stats());
        repository.create(thorin);

        assertThrows(HeroAccessDeniedException.class,
                () -> useCase.execute(thorin.getHeroId().toString(), BOB));
    }

    @Test
    void throwsHeroNotFoundWhenHeroDoesNotExist() {
        assertThrows(HeroNotFoundException.class,
                () -> useCase.execute(UUID.randomUUID().toString(), ALICE));
    }

    @Test
    void throwsInvalidHeroIdWhenIdIsMalformed() {
        assertThrows(InvalidHeroIdException.class,
                () -> useCase.execute("not-a-uuid", ALICE));
    }

    private static Map<Characteristic, Integer> stats() {
        Map<Characteristic, Integer> values = new EnumMap<>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            values.put(characteristic, 10);
        }
        return values;
    }
}
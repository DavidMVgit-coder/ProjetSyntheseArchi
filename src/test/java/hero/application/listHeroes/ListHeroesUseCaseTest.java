package hero.application.listHeroes;

import hero.infrastructure.InMemoryEquipmentCatalog;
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

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ListHeroesUseCaseTest {

    private InMemoryHeroRepository repository;
    private ListHeroesUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryHeroRepository();
        useCase = new ListHeroesUseCase(repository, new InMemoryEquipmentCatalog());
    }

    @Test
    void shouldReturnOnlyHeroesOwnedByPlayerInCreationOrder() {
        UUID playerA = UUID.randomUUID();
        UUID playerB = UUID.randomUUID();

        Hero hero1 = HeroFactory.createHeroLevel1(playerA, new HeroName("Aragorn"), Species.HUMAN, HeroClass.WARRIOR, baseStats());
        Hero hero2 = HeroFactory.createHeroLevel1(playerA, new HeroName("Nat"), Species.ELF, HeroClass.RANGER, baseStats());
        Hero hero3 = HeroFactory.createHeroLevel1(playerB, new HeroName("Steven"), Species.HUMAN, HeroClass.RANGER, baseStats());

        repository.create(hero1);
        repository.create(hero2);
        repository.create(hero3);

        List<HeroOutput> result = useCase.execute(playerA);

        assertEquals(2, result.size());
        assertEquals("Aragorn", result.get(0).name());
        assertEquals("Nat", result.get(1).name());
    }

    @Test
    void shouldReturnEmptyListWhenPlayerHasNoHeroes() {
        UUID playerWithoutHeroes = UUID.randomUUID();
        List<HeroOutput> result = useCase.execute(playerWithoutHeroes);
        assertTrue(result.isEmpty());
    }

    private static Map<Characteristic, Integer> baseStats() {
        Map<Characteristic, Integer> values = new EnumMap<>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            values.put(characteristic, 10);
        }
        return values;
    }
}
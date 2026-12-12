package hero.application.listHeroes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.*;
import hero.application.HeroOutput;
import hero.domain.Hero;
import hero.domain.HeroClass;
import hero.domain.HeroFactory;
import hero.domain.Species;
import hero.infrastructure.InMemoryHeroRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import hero.domain.Characteristic;
import hero.application.listHeroes.ListHeroesUseCase;
class ListHeroesUseCaseTest {

    private InMemoryHeroRepository repository;
    private ListHeroesUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryHeroRepository();
        useCase = new ListHeroesUseCase(repository);
    }

    @Test
    void shouldReturnOnlyHeroesOwnedByPlayer() {
        UUID playerA = UUID.randomUUID();
        UUID playerB = UUID.randomUUID();
        Map<Characteristic, Integer> baseValues = new EnumMap<>(Characteristic.class);
        Hero hero1 = HeroFactory.createHeroLevel1(playerA,
                "Aragorn",
                Species.HUMAN,
                HeroClass.WARRIOR,
                baseValues.put(Characteristic.STRENGTH,2);
        Hero hero2 = HeroFactory.createHeroLevel1(playerA, "nat", Species.ELF, HeroClass.RANGER, baseValues.put(Characteristic.WISDOM,5);
        Hero hero3 = HeroFactory.createHeroLevel1(playerB, "Steven", Species.HUMAN, HeroClass.MAGE, baseValues.put(Characteristic.STRENGTH,6);

        repository.create(hero1);
        repository.create(hero2);
        repository.create(hero3);

        List<HeroOutput> result = useCase.execute(playerA);

        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(h -> h.name().equals("Aragorn")));
        assertTrue(result.stream().anyMatch(h -> h.name().equals("Steven")));
    }

    @Test
    void shouldReturnEmptyListWhenPlayerHasNoHeroes() {
        UUID playerWithoutHeroes = UUID.randomUUID();
        List<HeroOutput> result = useCase.execute(playerWithoutHeroes);
        assertTrue(result.isEmpty());
    }
}
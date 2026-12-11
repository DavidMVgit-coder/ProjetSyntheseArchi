package hero.application.listHeroes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

        Hero hero1 = HeroFactory.createHeroLevel1(playerA, "Aragorn", Species.HUMAN, HeroClass.WARRIOR, List.of());
        Hero hero2 = HeroFactory.createHeroLevel1(playerA, "Legolas", Species.ELF, HeroClass.RANGER, List.of());
        Hero otherHero = HeroFactory.createHeroLevel1(playerB, "Gandalf", Species.HUMAN, HeroClass.MAGE, List.of());

        repository.create(hero1);
        repository.create(hero2);
        repository.create(otherHero);

        List<HeroOutput> result = useCase.execute(playerA);

        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(h -> h.name().equals("Aragorn")));
        assertTrue(result.stream().anyMatch(h -> h.name().equals("Legolas")));
    }

    @Test
    void shouldReturnEmptyListWhenPlayerHasNoHeroes() {
        UUID playerWithoutHeroes = UUID.randomUUID();
        List<HeroOutput> result = useCase.execute(playerWithoutHeroes);
        assertTrue(result.isEmpty());
    }
}
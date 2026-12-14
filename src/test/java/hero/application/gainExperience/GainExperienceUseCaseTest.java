package hero.application.gainExperience;

import hero.application.getHero.HeroNotFoundException;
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
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GainExperienceUseCaseTest {

    private InMemoryHeroRepository repository;
    private GainExperienceUseCase useCase;
    private Hero thorin;

    @BeforeEach
    void setUp() {
        repository = new InMemoryHeroRepository();
        useCase = new GainExperienceUseCase(repository);
        thorin = HeroFactory.createHeroLevel1(UUID.randomUUID(), new HeroName("Thorin"), Species.DWARF,
                HeroClass.WARRIOR, thorinValues());
        repository.create(thorin);
    }

    @Test
    void anEliminationGivesThreeHundredExperiencePointsImmediately() {
        GainExperienceOutput output = useCase.rewardElimination(thorin.getHeroId());

        assertEquals(300, output.experienceGained());
        assertEquals(300, output.experience());
        assertEquals(2, output.level());
    }

    @Test
    void reportsTheLevelUpAndTheNewHitPoints() {
        GainExperienceOutput output = useCase.rewardElimination(thorin.getHeroId());

        assertEquals(1, output.levelsGained());
        assertEquals(9, output.hitPointsGained());
        assertEquals(24, output.currentHitPoints());
        assertEquals(24, output.maxHitPoints());
    }

    @Test
    void theNewStateIsKeptInTheRepository() {
        useCase.rewardElimination(thorin.getHeroId());

        Hero stored = repository.fetchById(thorin.getHeroId()).orElseThrow();
        assertEquals(2, stored.getProgression().getLevel());
        assertEquals(300, stored.getProgression().getExperience());
        assertEquals(24, stored.getHealthPoints().getMaximum());
    }

    @Test
    void experienceAddsUpAcrossSeveralEliminations() {
        useCase.rewardElimination(thorin.getHeroId());
        useCase.rewardElimination(thorin.getHeroId());
        GainExperienceOutput output = useCase.rewardElimination(thorin.getHeroId());

        assertEquals(900, output.experience());
        assertEquals(3, output.level());
    }

    @Test
    void aWoundedHeroGainsTheSameAmountOfCurrentHitPoints() {
        thorin.takeDamage(10);

        GainExperienceOutput output = useCase.rewardElimination(thorin.getHeroId());

        assertEquals(14, output.currentHitPoints());
        assertEquals(24, output.maxHitPoints());
    }

    @Test
    void rejectsAnUnknownHero() {
        assertThrows(HeroNotFoundException.class, () -> useCase.rewardElimination(UUID.randomUUID()));
    }

    private static Map<Characteristic, Integer> thorinValues() {
        Map<Characteristic, Integer> values = new EnumMap<>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            values.put(characteristic, 10);
        }
        values.put(Characteristic.STRENGTH, 15);
        values.put(Characteristic.CONSTITUTION, 14);
        values.put(Characteristic.DEXTERITY, 12);
        values.put(Characteristic.INTELLIGENCE, 8);
        return values;
    }
}

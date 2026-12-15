package game.infrastructure;

import game.application.port.HeroStats;
import hero.application.HeroOutput;
import hero.application.createHero.CreateHeroCommand;
import hero.application.createHero.CreateHeroUseCase;
import hero.application.getHero.GetHeroUseCase;
import hero.infrastructure.InMemoryHeroRepository;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeroModuleStatsProviderTest {

    private final InMemoryHeroRepository repository = new InMemoryHeroRepository();
    private final HeroModuleStatsProvider provider =
            new HeroModuleStatsProvider(new GetHeroUseCase(repository, new hero.infrastructure.InMemoryEquipmentCatalog()));

    @Test
    void readsTheNameAndMaximumHitPointsOfAHeroFromTheHeroModule() {
        HeroOutput created = new CreateHeroUseCase(repository, new hero.infrastructure.InMemoryEquipmentCatalog()).execute(
                new CreateHeroCommand("Aria", "ELF", "RANGER", 10, 15, 12, 13, 14, 11), UUID.randomUUID());

        HeroStats stats = provider.findById(UUID.fromString(created.id())).orElseThrow();

        assertEquals(new HeroStats("Aria", 1, created.maxHitPoints()), stats);
    }

    @Test
    void returnsNothingForAnUnknownHero() {
        assertTrue(provider.findById(UUID.randomUUID()).isEmpty());
    }
}

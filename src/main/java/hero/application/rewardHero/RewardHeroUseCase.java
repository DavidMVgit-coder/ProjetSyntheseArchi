package hero.application.rewardHero;

import hero.application.getHero.HeroNotFoundException;
import hero.application.port.HeroRepository;
import hero.domain.Hero;
import hero.domain.exception.HeroInventoryFullException;

import java.util.Objects;
import java.util.UUID;

public final class RewardHeroUseCase {

    private static final int EXPERIENCE_PER_ELIMINATION = 300;
    private static final String HEALING_POTION_ID = "healing-potion";

    private final HeroRepository heroRepository;

    public RewardHeroUseCase(HeroRepository heroRepository) {
        this.heroRepository = Objects.requireNonNull(heroRepository);
    }

    public Output execute(UUID heroId) {
        Hero hero = heroRepository.fetchById(heroId)
                .orElseThrow(() -> new HeroNotFoundException(heroId.toString()));
        synchronized (hero) {
            int previousMaximum = hero.getHealthPoints().getMaximum();
            hero.gainExperience(EXPERIENCE_PER_ELIMINATION);
            int hitPointsGained = hero.getHealthPoints().getMaximum() - previousMaximum;
            boolean potionAdded = tryAddPotion(hero);
            heroRepository.save(hero);
            return new Output(EXPERIENCE_PER_ELIMINATION, hitPointsGained, potionAdded);
        }
    }

    private boolean tryAddPotion(Hero hero) {
        try {
            hero.addToInventory(HEALING_POTION_ID);
            return true;
        } catch (HeroInventoryFullException full) {
            return false;
        }
    }

    public record Output(int experienceGained, int hitPointsGained, boolean potionAdded) {
    }
}

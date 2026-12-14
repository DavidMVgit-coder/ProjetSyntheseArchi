package hero.application.rewardHero;

import hero.application.EquipmentOutput;
import hero.application.equipHero.EquipmentNotFoundException;
import hero.application.getHero.HeroNotFoundException;
import hero.application.port.EquipmentCatalog;
import hero.application.port.HeroRepository;
import hero.domain.Equipment;
import hero.domain.Hero;
import hero.domain.exception.HeroInventoryFullException;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class RewardHeroUseCase {

    private static final int EXPERIENCE_PER_ELIMINATION = 300;
    private static final String HEALING_POTION_ID = "healing-potion";

    private final HeroRepository heroRepository;
    private final EquipmentCatalog equipmentCatalog;

    public RewardHeroUseCase(HeroRepository heroRepository, EquipmentCatalog equipmentCatalog) {
        this.heroRepository = Objects.requireNonNull(heroRepository);
        this.equipmentCatalog = Objects.requireNonNull(equipmentCatalog);
    }

    public Output execute(UUID heroId) {
        Hero hero = heroRepository.fetchById(heroId)
                .orElseThrow(() -> new HeroNotFoundException(heroId.toString()));
        Equipment potion = equipmentCatalog.findById(HEALING_POTION_ID)
                .orElseThrow(() -> new EquipmentNotFoundException(HEALING_POTION_ID));
        synchronized (hero) {
            int previousMaximum = hero.getHealthPoints().getMaximum();
            hero.gainExperience(EXPERIENCE_PER_ELIMINATION);
            int hitPointsGained = hero.getHealthPoints().getMaximum() - previousMaximum;
            Optional<EquipmentOutput> itemGained = tryAddPotion(hero, potion);
            heroRepository.save(hero);
            return new Output(EXPERIENCE_PER_ELIMINATION, hitPointsGained, itemGained);
        }
    }

    private Optional<EquipmentOutput> tryAddPotion(Hero hero, Equipment potion) {
        try {
            hero.addToInventory(potion.id());
            return Optional.of(EquipmentOutput.from(potion));
        } catch (HeroInventoryFullException full) {
            return Optional.empty();
        }
    }

    public record Output(int experienceGained, int hitPointsGained, Optional<EquipmentOutput> itemGained) {
    }
}

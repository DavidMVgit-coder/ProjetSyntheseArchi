package hero.application.useItem;

import hero.application.HeroAccessDeniedException;
import hero.application.equipHero.EquipmentNotFoundException;
import hero.application.getHero.HeroNotFoundException;
import hero.application.port.CombatStatus;
import hero.application.port.EquipmentCatalog;
import hero.application.port.HeroRepository;
import hero.domain.Dice;
import hero.domain.Equipment;
import hero.domain.Hero;

import java.util.Objects;
import java.util.UUID;

public class UseItemUseCase {

    private final HeroRepository heroRepository;
    private final EquipmentCatalog equipmentCatalog;
    private final CombatStatus combatStatus;
    private final Dice dice;

    public UseItemUseCase(HeroRepository heroRepository, EquipmentCatalog equipmentCatalog,
                          CombatStatus combatStatus, Dice dice) {
        this.heroRepository = Objects.requireNonNull(heroRepository);
        this.equipmentCatalog = Objects.requireNonNull(equipmentCatalog);
        this.combatStatus = Objects.requireNonNull(combatStatus);
        this.dice = Objects.requireNonNull(dice);
    }

    public UseItemOutput execute(UUID heroId, String equipmentId, UUID authenticatedPlayerId) {
        Hero hero = heroRepository.fetchById(heroId)
                .orElseThrow(() -> new HeroNotFoundException(heroId.toString()));
        if (!hero.isOwnedBy(authenticatedPlayerId)) {
            throw new HeroAccessDeniedException();
        }

        Equipment item = equipmentCatalog.findById(equipmentId)
                .orElseThrow(() -> new EquipmentNotFoundException(equipmentId));

        if (combatStatus.isEliminatedFromOngoingGame(heroId)) {
            throw new HeroOutOfCombatException();
        }

        int healed = hero.useItem(item, dice);
        heroRepository.save(hero);

        return new UseItemOutput(item.id(), healed,
                hero.getHealthPoints().getCurrent(), hero.getHealthPoints().getMaximum());
    }
}

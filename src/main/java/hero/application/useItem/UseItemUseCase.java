package hero.application.useItem;

import hero.application.EquipmentNotFoundException;
import hero.application.HeroOutOfCombatException;
import hero.application.OwnedHeroes;
import hero.application.port.CombatStatus;
import hero.application.port.EquipmentCatalog;
import hero.application.port.HeroRepository;
import hero.application.port.OngoingGameHealing;
import hero.domain.Dice;
import hero.domain.Equipment;
import hero.domain.Hero;

import java.util.Objects;
import java.util.UUID;

public class UseItemUseCase {

    private final HeroRepository heroRepository;
    private final EquipmentCatalog equipmentCatalog;
    private final CombatStatus combatStatus;
    private final OngoingGameHealing ongoingGameHealing;
    private final Dice dice;

    public UseItemUseCase(HeroRepository heroRepository, EquipmentCatalog equipmentCatalog,
                          CombatStatus combatStatus, OngoingGameHealing ongoingGameHealing, Dice dice) {
        this.heroRepository = Objects.requireNonNull(heroRepository);
        this.equipmentCatalog = Objects.requireNonNull(equipmentCatalog);
        this.combatStatus = Objects.requireNonNull(combatStatus);
        this.ongoingGameHealing = Objects.requireNonNull(ongoingGameHealing);
        this.dice = Objects.requireNonNull(dice);
    }

    public UseItemOutput execute(UUID heroId, String equipmentId, UUID authenticatedPlayerId) {
        Hero hero = OwnedHeroes.find(heroRepository, heroId, authenticatedPlayerId);

        Equipment item = equipmentCatalog.findById(equipmentId)
                .orElseThrow(() -> new EquipmentNotFoundException(equipmentId));

        if (combatStatus.isEliminatedFromOngoingGame(heroId)) {
            throw new HeroOutOfCombatException();
        }

        int healing = hero.drinkPotion(item, dice);
        UseItemOutput output = ongoingGameHealing.heal(heroId, healing)
                .map(inGame -> new UseItemOutput(item.id(), inGame.healed(),
                        inGame.currentHitPoints(), inGame.maxHitPoints()))
                .orElseGet(() -> new UseItemOutput(item.id(), hero.heal(healing),
                        hero.getHealthPoints().getCurrent(), hero.getHealthPoints().getMaximum()));
        heroRepository.save(hero);
        return output;
    }
}

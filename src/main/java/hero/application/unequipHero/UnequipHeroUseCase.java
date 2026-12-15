package hero.application.unequipHero;

import hero.application.HeroAccessDeniedException;
import hero.application.HeroOutput;
import hero.application.HeroOutputMapper;
import hero.application.port.EquipmentCatalog;
import hero.application.getHero.HeroNotFoundException;
import hero.application.port.CombatStatus;
import hero.application.port.HeroRepository;
import hero.application.useItem.HeroOutOfCombatException;
import hero.domain.Hero;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

public class UnequipHeroUseCase {

    private final HeroRepository heroRepository;
    private final CombatStatus combatStatus;
    private final HeroOutputMapper outputMapper;

    public UnequipHeroUseCase(HeroRepository heroRepository, CombatStatus combatStatus,
            EquipmentCatalog equipmentCatalog) {
        this.heroRepository = Objects.requireNonNull(heroRepository);
        this.combatStatus = Objects.requireNonNull(combatStatus);
        this.outputMapper = new HeroOutputMapper(equipmentCatalog);
    }

    public HeroOutput unequipWeapon(UUID heroId, UUID authenticatedPlayerId) {
        return unequip(heroId, authenticatedPlayerId, Hero::unequipWeapon);
    }

    public HeroOutput unequipArmor(UUID heroId, UUID authenticatedPlayerId) {
        return unequip(heroId, authenticatedPlayerId, Hero::unequipArmor);
    }

    private HeroOutput unequip(UUID heroId, UUID authenticatedPlayerId, Consumer<Hero> removeEquipment) {
        Hero hero = heroRepository.fetchById(heroId)
                .orElseThrow(() -> new HeroNotFoundException(heroId.toString()));
        if (!hero.isOwnedBy(authenticatedPlayerId)) {
            throw new HeroAccessDeniedException();
        }
        if (combatStatus.isEliminatedFromOngoingGame(heroId)) {
            throw new HeroOutOfCombatException();
        }

        synchronized (hero) {
            removeEquipment.accept(hero);
            heroRepository.save(hero);
            return outputMapper.toOutput(hero);
        }
    }
}

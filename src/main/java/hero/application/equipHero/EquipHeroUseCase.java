package hero.application.equipHero;

import hero.application.HeroAccessDeniedException;
import hero.application.HeroOutput;
import hero.application.HeroOutputMapper;
import hero.application.getHero.HeroNotFoundException;
import hero.application.port.EquipmentCatalog;
import hero.application.port.HeroRepository;
import hero.domain.Equipment;
import hero.domain.Hero;

import java.util.Objects;
import java.util.UUID;

public class EquipHeroUseCase {

    private final HeroRepository heroRepository;
    private final EquipmentCatalog equipmentCatalog;
    private final HeroOutputMapper outputMapper;

    public EquipHeroUseCase(HeroRepository heroRepository, EquipmentCatalog equipmentCatalog) {
        this.heroRepository = Objects.requireNonNull(heroRepository);
        this.equipmentCatalog = Objects.requireNonNull(equipmentCatalog);
        this.outputMapper = new HeroOutputMapper(equipmentCatalog);
    }

    public HeroOutput equipWeapon(UUID heroId, String equipmentId, UUID authenticatedPlayerId) {
        Hero hero = findOwnedHero(heroId, authenticatedPlayerId);
        Equipment equipment = findEquipment(equipmentId);

        hero.equipWeapon(equipment);
        heroRepository.save(hero);

        return outputMapper.toOutput(hero);
    }

    public HeroOutput equipArmor(UUID heroId, String equipmentId, UUID authenticatedPlayerId) {
        Hero hero = findOwnedHero(heroId, authenticatedPlayerId);
        Equipment equipment = findEquipment(equipmentId);

        hero.equipArmor(equipment);
        heroRepository.save(hero);

        return outputMapper.toOutput(hero);
    }

    private Hero findOwnedHero(UUID heroId, UUID authenticatedPlayerId) {
        Hero hero = heroRepository.fetchById(heroId)
                .orElseThrow(() -> new HeroNotFoundException(heroId.toString()));

        if (!hero.isOwnedBy(authenticatedPlayerId)) {
            throw new HeroAccessDeniedException();
        }
        return hero;
    }

    private Equipment findEquipment(String equipmentId) {
        return equipmentCatalog.findById(equipmentId)
                .orElseThrow(() -> new EquipmentNotFoundException(equipmentId));
    }
}

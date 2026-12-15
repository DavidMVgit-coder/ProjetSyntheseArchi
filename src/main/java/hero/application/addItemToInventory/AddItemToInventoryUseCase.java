package hero.application.addItemToInventory;

import hero.application.HeroAccessDeniedException;
import hero.application.HeroOutput;
import hero.application.HeroOutputMapper;
import hero.application.InvalidHeroInputException;
import hero.application.equipHero.EquipmentNotFoundException;
import hero.application.getHero.HeroNotFoundException;
import hero.application.getHero.InvalidHeroIdException;
import hero.application.port.EquipmentCatalog;
import hero.application.port.HeroRepository;
import hero.domain.Equipment;
import hero.domain.Hero;

import java.util.Objects;
import java.util.UUID;

public final class AddItemToInventoryUseCase {

    private final HeroRepository heroRepository;
    private final EquipmentCatalog equipmentCatalog;
    private final HeroOutputMapper outputMapper;

    public AddItemToInventoryUseCase(HeroRepository heroRepository, EquipmentCatalog equipmentCatalog) {
        this.heroRepository = Objects.requireNonNull(heroRepository);
        this.equipmentCatalog = Objects.requireNonNull(equipmentCatalog);
        this.outputMapper = new HeroOutputMapper(equipmentCatalog);
    }

    public HeroOutput execute(String heroId, String equipmentId, UUID authenticatedPlayerId) {
        UUID id = parseHeroId(heroId);
        if (equipmentId == null || equipmentId.isBlank()) {
            throw new InvalidHeroInputException("Le champ equipmentId est obligatoire.");
        }

        Hero hero = heroRepository.fetchById(id).orElseThrow(() -> new HeroNotFoundException(heroId));
        if (!hero.isOwnedBy(authenticatedPlayerId)) {
            throw new HeroAccessDeniedException();
        }

        Equipment equipment = equipmentCatalog.findById(equipmentId)
                .orElseThrow(() -> new EquipmentNotFoundException(equipmentId));
        synchronized (hero) {
            hero.addToInventory(equipment.id());
            heroRepository.save(hero);
            return outputMapper.toOutput(hero);
        }
    }

    private UUID parseHeroId(String heroId) {
        UUID id;
        try {
            id = UUID.fromString(heroId);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new InvalidHeroIdException(heroId);
        }
        if (!id.toString().equalsIgnoreCase(heroId)) {
            throw new InvalidHeroIdException(heroId);
        }
        return id;
    }
}

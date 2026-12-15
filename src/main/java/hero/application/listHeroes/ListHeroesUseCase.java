package hero.application.listHeroes;

import hero.application.HeroOutput;
import hero.application.HeroOutputMapper;
import hero.application.port.EquipmentCatalog;
import hero.application.port.HeroRepository;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class ListHeroesUseCase {

    private final HeroRepository heroRepository;
    private final HeroOutputMapper outputMapper;

    public ListHeroesUseCase(HeroRepository heroRepository, EquipmentCatalog equipmentCatalog) {
        this.heroRepository = Objects.requireNonNull(heroRepository);
        this.outputMapper = new HeroOutputMapper(equipmentCatalog);
    }

    public List<HeroOutput> execute(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId must not be null");
        return heroRepository.findByOwnerId(playerId).stream()
                .map(outputMapper::toOutput)
                .toList();
    }
}
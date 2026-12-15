package hero.application.getHero;

import hero.application.HeroNotFoundException;
import hero.application.HeroOutput;
import hero.application.HeroOutputMapper;
import hero.application.InvalidHeroIdException;
import hero.application.OwnedHeroes;
import hero.application.port.EquipmentCatalog;
import hero.application.port.HeroRepository;
import hero.domain.Hero;

import java.util.Objects;
import java.util.UUID;

public class GetHeroUseCase {

    private final HeroRepository repository;
    private final HeroOutputMapper outputMapper;

    public GetHeroUseCase(HeroRepository repository, EquipmentCatalog equipmentCatalog) {
        this.repository = Objects.requireNonNull(repository);
        this.outputMapper = new HeroOutputMapper(equipmentCatalog);
    }

    public HeroOutput execute(String id) {
        UUID heroId = parseHeroId(id);
        return repository.fetchById(heroId)
                .map(outputMapper::toOutput)
                .orElseThrow(() -> new HeroNotFoundException(id));
    }

    public HeroOutput execute(String id, UUID authenticatedPlayerId) {
        Objects.requireNonNull(authenticatedPlayerId, "Le joueur authentifié est obligatoire.");
        UUID heroId = parseHeroId(id);

        Hero hero = OwnedHeroes.find(repository, heroId, authenticatedPlayerId);

        return outputMapper.toOutput(hero);
    }

    private static UUID parseHeroId(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new InvalidHeroIdException(id);
        }
    }
}
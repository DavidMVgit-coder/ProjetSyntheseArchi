package hero.application.getHero;

import hero.application.HeroAccessDeniedException;
import hero.application.HeroOutput;
import hero.application.HeroOutputMapper;
import hero.application.port.HeroRepository;
import hero.domain.Hero;

import java.util.Objects;
import java.util.UUID;

public class GetHeroUseCase {

    private final HeroRepository repository;
    private final HeroOutputMapper outputMapper = new HeroOutputMapper();

    public GetHeroUseCase(HeroRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public HeroOutput execute(String id) {
        UUID heroId = parseHeroId(id);
        return repository.fetchById(heroId)
                .map(outputMapper::toOutput)
                .orElseThrow(() -> new HeroNotFoundException(id));
    }

    public HeroOutput execute(String id, UUID authenticatedPlayerId) {
        Objects.requireNonNull(authenticatedPlayerId, "authenticatedPlayerId has to be null");
        UUID heroId = parseHeroId(id);

        Hero hero = repository.fetchById(heroId)
                .orElseThrow(() -> new HeroNotFoundException(id));

        if (!hero.isOwnedBy(authenticatedPlayerId)) {
            throw new HeroAccessDeniedException();
        }

        return outputMapper.toOutput(hero);
    }


    private static UUID parseHeroId(String id) {
        try {
            heroId = UUID.fromString(id);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new InvalidHeroIdException(id);
        }

        return repository.fetchById(heroId)
                .map(outputMapper::toOutput)
                .orElseThrow(() -> new HeroNotFoundException(id));
    }
    public HeroOutput execute(String id, UUID authenticatedPlayerId) {
        Objects.requireNonNull(authenticatedPlayerId, "authenticatedPlayerId must not be null");
        UUID heroId = parseHeroId(id);

        Hero hero = repository.fetchById(heroId)
                .orElseThrow(() -> new HeroNotFoundException(id));

        if (!hero.isOwnedBy(authenticatedPlayerId)) {
            throw new HeroAccessDeniedException();
        }

        return outputMapper.toOutput(hero);
    }

}

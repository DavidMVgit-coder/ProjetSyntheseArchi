package hero.application;

import hero.application.getHero.HeroNotFoundException;
import hero.application.port.HeroRepository;
import hero.domain.Hero;

import java.util.UUID;

public final class OwnedHeroes {

    private OwnedHeroes() {
    }

    public static Hero find(HeroRepository repository, UUID heroId, UUID playerId) {
        Hero hero = repository.fetchById(heroId)
                .orElseThrow(() -> new HeroNotFoundException(heroId.toString()));
        if (!hero.isOwnedBy(playerId)) {
            throw new HeroAccessDeniedException();
        }
        return hero;
    }
}

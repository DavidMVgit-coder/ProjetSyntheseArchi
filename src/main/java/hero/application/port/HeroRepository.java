package hero.application.port;

import hero.domain.Hero;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HeroRepository {

    void create(Hero hero);

    Optional<Hero> fetchById(UUID heroId);

    void save(Hero hero);

    List<Hero> findByOwnerId(UUID ownerId);
}
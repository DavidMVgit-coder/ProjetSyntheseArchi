package hero.application.listHeroes;

import hero.application.HeroOutput;
import hero.application.HeroOutputMapper;
import hero.application.port.HeroRepository;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class ListHeroesUseCase {

    private final HeroRepository heroRepository;
    private final HeroOutputMapper outputMapper = new HeroOutputMapper();

    public ListHeroesUseCase(HeroRepository heroRepository) {
        this.heroRepository = Objects.requireNonNull(heroRepository);
    }

    public List<HeroOutput> execute(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId must not be null");
        return heroRepository.findByOwnerId(playerId).stream()
                .map(outputMapper::toOutput)
                .toList();
    }
}
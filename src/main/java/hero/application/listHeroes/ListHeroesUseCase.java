package application.ListHeroes;

import application.HeroOutputMapper;
import application.HeroSummaryOutput;
import application.port.HeroRepository;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class ListHeroesUseCase {

    private final HeroRepository repository;
    private final HeroOutputMapper outputMapper;

    public ListHeroesUseCase(HeroRepository repository) {
        this(repository, new HeroOutputMapper());
    }

    ListHeroesUseCase(HeroRepository repository, HeroOutputMapper outputMapper) {
        this.repository = repository;
        this.outputMapper = outputMapper;
    }


    public List<HeroSummaryOutput> execute(UUID playerId) {
        Objects.requireNonNull(playerId, "Le joueur est obligatoire.");

        return repository.findByOwner(playerId).stream()
                .map(outputMapper::toSummary)
                .toList();
    }
}

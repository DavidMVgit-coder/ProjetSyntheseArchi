package application.GetHero;

import application.HeroAccessDeniedException;
import application.HeroOutputMapper;
import application.HeroSheetOutput;
import application.port.HeroRepository;
import domain.entites.Hero;
import domain.exception.HeroNotFoundException;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class GetHeroUseCase {

    private final HeroRepository repository;
    private final HeroOutputMapper outputMapper;

    public GetHeroUseCase(HeroRepository repository) {
        this(repository, new HeroOutputMapper());
    }

    GetHeroUseCase(HeroRepository repository, HeroOutputMapper outputMapper) {
        this.repository = repository;
        this.outputMapper = outputMapper;
    }


    public HeroSheetOutput execute(UUID playerId, String heroId) {
        Objects.requireNonNull(playerId, "Le joueur est obligatoire.");

        Hero hero = parse(heroId)
                .flatMap(repository::fetchById)
                .orElseThrow(() -> new HeroNotFoundException(heroId));

        if (!hero.isOwnedBy(playerId)) {
            throw new HeroAccessDeniedException();
        }

        return outputMapper.toSheet(hero);
    }

    private static Optional<UUID> parse(String heroId) {
        try {
            return Optional.of(UUID.fromString(heroId));
        } catch (IllegalArgumentException | NullPointerException exception) {
            return Optional.empty();
        }
    }
}

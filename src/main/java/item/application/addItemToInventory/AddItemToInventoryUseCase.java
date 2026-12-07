package item.application.addItemToInventory;

import hero.application.getHero.HeroNotFoundException;
import hero.application.getHero.InvalidHeroIdException;
import hero.application.port.HeroRepository;
import hero.domain.Hero;

import java.util.Objects;
import java.util.UUID;

public final class AddItemToInventoryUseCase {

    private final HeroRepository heroRepository;

    public AddItemToInventoryUseCase(HeroRepository heroRepository) {
        this.heroRepository = Objects.requireNonNull(heroRepository);
    }

    public void execute(String heroId, String itemName) {
        UUID id = parseHeroId(heroId);
        if (itemName == null || itemName.isBlank()) {
            throw new InvalidItemNameException();
        }

        Hero hero = heroRepository.fetchById(id).orElseThrow(() -> new HeroNotFoundException(heroId));
        hero.addItemToInventory(itemName.strip());
        heroRepository.save(hero);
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

    public static final class InvalidItemNameException extends RuntimeException {
        public InvalidItemNameException() {
            super("Le nom de l'objet est obligatoire.");
        }
    }
}

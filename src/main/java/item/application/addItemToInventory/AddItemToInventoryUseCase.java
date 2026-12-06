package item.application.addItemToInventory;

import hero.application.getHero.HeroNotFoundException;
import hero.application.getHero.InvalidHeroIdException;
import hero.application.port.HeroRepository;
import item.application.port.InventoryRepository;
import item.domain.Item;

import java.util.Objects;
import java.util.UUID;

public final class AddItemToInventoryUseCase {

    private final HeroRepository heroRepository;
    private final InventoryRepository inventoryRepository;

    public AddItemToInventoryUseCase(HeroRepository heroRepository, InventoryRepository inventoryRepository) {
        this.heroRepository = Objects.requireNonNull(heroRepository);
        this.inventoryRepository = Objects.requireNonNull(inventoryRepository);
    }

    public void execute(String heroId, String itemName) {
        UUID id = parseHeroId(heroId);
        if (itemName == null || itemName.isBlank()) {
            throw new InvalidItemNameException();
        }

        heroRepository.fetchById(id).orElseThrow(() -> new HeroNotFoundException(heroId));
        inventoryRepository.getOrCreate(id).addItem(new Item(itemName.strip()));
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

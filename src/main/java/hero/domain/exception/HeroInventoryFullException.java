package hero.domain.exception;

public class HeroInventoryFullException extends RuntimeException {

    public HeroInventoryFullException() {
        super("L'inventaire du héros est plein.");
    }
}

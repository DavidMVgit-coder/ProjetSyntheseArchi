package hero.domain.exception;

public class HeroInventoryFullException extends DomainException {

    public HeroInventoryFullException() {
        super("L'inventaire du héros est plein.");
    }
}

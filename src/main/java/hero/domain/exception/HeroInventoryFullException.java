package hero.domain.exception;

public final class HeroInventoryFullException extends IllegalStateException {

    public HeroInventoryFullException() {
        super("L'inventaire est plein.");
    }
}

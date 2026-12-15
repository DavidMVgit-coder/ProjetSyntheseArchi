package hero.domain.exception;

public class ItemNotUsableException extends DomainException {

    public ItemNotUsableException(String equipmentId) {
        super("L'équipement '" + equipmentId + "' ne s'utilise pas.");
    }
}

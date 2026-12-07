package hero.domain.exception;

public class ItemNotUsableException extends RuntimeException {

    public ItemNotUsableException(String equipmentId) {
        super("L'équipement '" + equipmentId + "' ne s'utilise pas.");
    }
}

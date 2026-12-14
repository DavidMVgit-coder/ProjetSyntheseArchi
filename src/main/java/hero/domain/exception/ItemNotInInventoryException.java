package hero.domain.exception;

public class ItemNotInInventoryException extends DomainException {

    public ItemNotInInventoryException(String equipmentId) {
        super("Le héros ne possède pas l'équipement '" + equipmentId + "' dans son inventaire.");
    }
}

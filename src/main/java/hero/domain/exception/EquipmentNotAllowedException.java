package hero.domain.exception;

public class EquipmentNotAllowedException extends RuntimeException {

    public EquipmentNotAllowedException(String message) {
        super(message);
    }
}

package hero.domain.exception;

import hero.domain.Characteristic;

public class MissingValueCharacteristicException extends DomainException {

    public MissingValueCharacteristicException(Characteristic characteristic) {
        super("Il manque une valeur pour " + characteristic + ".");
    }
}

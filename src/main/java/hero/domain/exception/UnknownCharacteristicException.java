package hero.domain.exception;

public class UnknownCharacteristicException extends DomainException {
  public UnknownCharacteristicException(String message) {
    super(message);
  }
}

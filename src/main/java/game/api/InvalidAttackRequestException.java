package game.api;

public final class InvalidAttackRequestException extends RuntimeException {

    public InvalidAttackRequestException(String message) {
        super(message);
    }
}

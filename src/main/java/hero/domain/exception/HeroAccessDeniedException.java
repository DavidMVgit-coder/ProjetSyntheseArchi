package domain;

public class HeroAccessDeniedException extends RuntimeException {

    public HeroAccessDeniedException() {
        super("Ce héros appartient à un autre joueur.");
    }
}

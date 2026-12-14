package hero.application;

public class HeroAccessDeniedException extends RuntimeException {

    public HeroAccessDeniedException() {
        super("Ce héros appartient à un autre joueur.");
    }
}

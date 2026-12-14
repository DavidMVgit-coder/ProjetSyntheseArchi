package hero.application.useItem;

public class HeroOutOfCombatException extends RuntimeException {

    public HeroOutOfCombatException() {
        super("Le héros est éliminé de la partie en cours et ne peut rien utiliser avant la fin de la partie.");
    }
}

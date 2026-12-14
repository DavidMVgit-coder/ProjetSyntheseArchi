package game.domain.exception;

public final class InvalidAttackException extends RuntimeException {

    private final Reason reason;

    public InvalidAttackException(Reason reason) {
        super(reason.message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }

    public enum Reason {
        SAME_HERO("Un héros ne peut pas s'attaquer lui-même."),
        HERO_NOT_IN_GAME("Le héros attaquant ne participe à aucune partie en cours."),
        DIFFERENT_GAMES("Les deux héros doivent participer à la même partie en cours."),
        AMBIGUOUS_GAME("Les deux héros participent à plusieurs parties en cours ensemble."),
        ATTACKER_NOT_OWNED("Ce héros appartient à un autre joueur."),
        HERO_ELIMINATED("Un héros éliminé ne peut ni attaquer ni être ciblé."),
        NO_WEAPON("Le héros doit avoir une arme équipée pour attaquer."),
        UNKNOWN_WEAPON("L'arme équipée ne possède pas de règles d'attaque.");

        private final String message;

        Reason(String message) {
            this.message = message;
        }
    }
}

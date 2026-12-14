package game.application.createGame;

import java.util.UUID;

public class UnknownGameHeroException extends RuntimeException {

    public UnknownGameHeroException(UUID heroId) {
        super("Le héros '" + heroId + "' est introuvable : la partie ne peut pas être créée.");
    }
}

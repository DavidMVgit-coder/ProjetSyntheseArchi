package game.domain;

import game.domain.exception.InvalidGameException;

import java.util.regex.Pattern;

public record GameId(String value) {

    private static final String PREFIX = "g-";
    private static final Pattern FORMAT = Pattern.compile(PREFIX + "[1-9][0-9]*");

    public GameId {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new InvalidGameException("L'identifiant de partie '" + value + "' n'est pas valide.");
        }
    }

    public static GameId fromSequence(long number) {
        return new GameId(PREFIX + number);
    }

    @Override
    public String toString() {
        return value;
    }
}

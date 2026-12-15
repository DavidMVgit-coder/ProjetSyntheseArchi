package game.domain;

import game.domain.exception.InvalidGameException;

import java.util.Objects;
import java.util.UUID;

public final class Participant {

    private static final int MIN_MAX_HIT_POINTS = 1;

    private final UUID playerId;
    private final UUID heroId;
    private final String heroName;
    private final int currentHitPoints;
    private final int maxHitPoints;

    private Participant(UUID playerId, UUID heroId, String heroName, int currentHitPoints, int maxHitPoints) {
        this.playerId = Objects.requireNonNull(playerId, "L'identifiant du joueur est obligatoire.");
        this.heroId = Objects.requireNonNull(heroId, "L'identifiant du héros est obligatoire.");
        if (heroName == null || heroName.isBlank()) {
            throw new InvalidGameException("Le nom du héros est obligatoire.");
        }
        if (maxHitPoints < MIN_MAX_HIT_POINTS) {
            throw new InvalidGameException(
                    "Le maximum de PV d'un héros doit être d'au moins " + MIN_MAX_HIT_POINTS + ".");
        }
        this.heroName = heroName;
        this.currentHitPoints = currentHitPoints;
        this.maxHitPoints = maxHitPoints;
    }

    public static Participant withFullHealth(UUID playerId, UUID heroId, String heroName, int maxHitPoints) {
        return new Participant(playerId, heroId, heroName, maxHitPoints, maxHitPoints);
    }

    Participant withDamage(int damage) {
        if (damage == 0) {
            return this;
        }
        return new Participant(playerId, heroId, heroName, Math.max(0, currentHitPoints - damage), maxHitPoints);
    }

    Participant withHealing(int healing) {
        return new Participant(playerId, heroId, heroName, Math.min(maxHitPoints, currentHitPoints + healing),
                maxHitPoints);
    }

    Participant withAdditionalHitPoints(int gain) {
        return new Participant(playerId, heroId, heroName, currentHitPoints + gain, maxHitPoints + gain);
    }

    Participant restored() {
        return new Participant(playerId, heroId, heroName, maxHitPoints, maxHitPoints);
    }

    public boolean isEliminated() {
        return currentHitPoints == 0;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public UUID getHeroId() {
        return heroId;
    }

    public String getHeroName() {
        return heroName;
    }

    public int getCurrentHitPoints() {
        return currentHitPoints;
    }

    public int getMaxHitPoints() {
        return maxHitPoints;
    }
}

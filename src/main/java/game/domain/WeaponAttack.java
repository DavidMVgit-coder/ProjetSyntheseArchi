package game.domain;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.IntUnaryOperator;

public enum WeaponAttack {

    LONGSWORD("longsword", 8, false),
    AXE("axe", 10, false),
    MACE("mace", 6, false),
    DAGGER("dagger", 4, true),
    BOW("bow", 8, true),
    STAFF("staff", 6, false),
    FISTS(null, 4, false);

    private static final int ATTACK_DIE_SIDES = 20;
    private static final int PROFICIENCY_BONUS = 2;

    private final String equipmentId;
    private final int damageDieSides;
    private final boolean usesDexterity;

    WeaponAttack(String equipmentId, int damageDieSides, boolean usesDexterity) {
        this.equipmentId = equipmentId;
        this.damageDieSides = damageDieSides;
        this.usesDexterity = usesDexterity;
    }

    public static Optional<WeaponAttack> findById(String equipmentId) {
        return Arrays.stream(values())
                .filter(weapon -> weapon.equipmentId != null && weapon.equipmentId.equals(equipmentId))
                .findFirst();
    }

    public Roll roll(IntUnaryOperator dice, int strengthModifier, int dexterityModifier, int targetArmorClass) {
        int modifier = usesDexterity ? dexterityModifier : strengthModifier;
        int naturalRoll = dice.applyAsInt(ATTACK_DIE_SIDES);
        int attackTotal = naturalRoll + modifier + PROFICIENCY_BONUS;
        Outcome outcome = switch (naturalRoll) {
            case 1 -> Outcome.CRITICAL_MISS;
            case ATTACK_DIE_SIDES -> Outcome.CRITICAL_HIT;
            default -> attackTotal >= targetArmorClass ? Outcome.HIT : Outcome.MISS;
        };
        if (outcome.isMiss()) {
            return new Roll(naturalRoll, attackTotal, targetArmorClass, outcome, 0);
        }

        int damage = dice.applyAsInt(damageDieSides) + modifier;
        if (outcome == Outcome.CRITICAL_HIT) {
            damage += dice.applyAsInt(damageDieSides);
        }
        return new Roll(naturalRoll, attackTotal, targetArmorClass, outcome, Math.max(0, damage));
    }

    public enum Outcome {
        HIT, MISS, CRITICAL_HIT, CRITICAL_MISS;

        private boolean isMiss() {
            return this == MISS || this == CRITICAL_MISS;
        }
    }

    public record Roll(int naturalRoll, int attackTotal, int targetArmorClass, Outcome outcome, int damage) {
        public Roll {
            if (naturalRoll < 1 || naturalRoll > ATTACK_DIE_SIDES || outcome == null
                    || damage < 0 || (outcome.isMiss() && damage > 0)) {
                throw new IllegalArgumentException("Le résultat du jet d'attaque est invalide.");
            }
        }
    }
}

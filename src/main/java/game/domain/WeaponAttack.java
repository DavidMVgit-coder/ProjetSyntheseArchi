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
    STAFF("staff", 6, false);

    private static final int ATTACK_DIE_SIDES = 20;
    private static final int CRITICAL_MISS = 1;
    private static final int CRITICAL_HIT = 20;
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
        return Arrays.stream(values()).filter(weapon -> weapon.equipmentId.equals(equipmentId)).findFirst();
    }

    public Roll roll(IntUnaryOperator dice, int strengthModifier, int dexterityModifier, int targetArmorClass) {
        int modifier = usesDexterity ? dexterityModifier : strengthModifier;
        int naturalRoll = dice.applyAsInt(ATTACK_DIE_SIDES);
        boolean critical = naturalRoll == CRITICAL_HIT;
        int attackTotal = naturalRoll + modifier + PROFICIENCY_BONUS;
        if (naturalRoll == CRITICAL_MISS || (!critical && attackTotal < targetArmorClass)) {
            return new Roll(false, false, 0);
        }

        int damage = dice.applyAsInt(damageDieSides) + modifier;
        if (critical) {
            damage += dice.applyAsInt(damageDieSides);
        }
        return new Roll(true, critical, Math.max(0, damage));
    }

    public record Roll(boolean hit, boolean critical, int damage) {
        public Roll {
            if (damage < 0 || (!hit && (critical || damage > 0))) {
                throw new IllegalArgumentException("Le résultat du jet d'attaque est invalide.");
            }
        }
    }
}

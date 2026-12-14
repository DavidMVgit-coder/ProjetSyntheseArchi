package hero.domain;

import java.util.Objects;

public record Equipment(String id, String name, EquipmentType type, String damageDie, Characteristic ability,
                        ArmorCategory category, Integer baseArmorClass, String healing) {

    public Equipment {
        Objects.requireNonNull(id, "L'identifiant de l'équipement est obligatoire.");
        Objects.requireNonNull(name, "Le nom de l'équipement est obligatoire.");
        Objects.requireNonNull(type, "Le type de l'équipement est obligatoire.");
        requireOnlyFor(damageDie != null, type == EquipmentType.WEAPON, "Le dé de dégâts", "une arme");
        requireOnlyFor(category != null || baseArmorClass != null, type == EquipmentType.ARMOR,
                "La catégorie et la classe d'armure", "une armure");
        requireOnlyFor(healing != null, type == EquipmentType.POTION, "Le soin", "une potion");
        requireOnlyFor(ability != null, type == EquipmentType.WEAPON || type == EquipmentType.ARMOR,
                "La caractéristique", "une arme ou une armure");
    }

    public Equipment(String id, String name, EquipmentType type) {
        this(id, name, type, null, null, null, null, null);
    }

    public static Equipment weapon(String id, String name, String damageDie, Characteristic ability) {
        return new Equipment(id, name, EquipmentType.WEAPON, Objects.requireNonNull(damageDie),
                Objects.requireNonNull(ability), null, null, null);
    }

    public static Equipment armor(String id, String name, ArmorCategory category, int baseArmorClass,
                                  Characteristic ability) {
        return new Equipment(id, name, EquipmentType.ARMOR, null, ability,
                Objects.requireNonNull(category), baseArmorClass, null);
    }

    public static Equipment potion(String id, String name, String healing) {
        return new Equipment(id, name, EquipmentType.POTION, null, null, null, null,
                Objects.requireNonNull(healing));
    }

    private static void requireOnlyFor(boolean present, boolean allowed, String field, String allowedFor) {
        if (present && !allowed) {
            throw new IllegalArgumentException(field + " ne s'applique qu'à " + allowedFor + ".");
        }
    }
}

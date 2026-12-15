package hero.domain;

public enum HeroClass {

    WARRIOR(12, Characteristic.STRENGTH, "longsword", "chain-mail"),
    RANGER(10, Characteristic.DEXTERITY, "bow", "leather-armor");

    private final int baseHp;
    private final Characteristic dominantAttribute;
    private final String startingWeaponId;
    private final String startingArmorId;

    HeroClass(int baseHp, Characteristic dominantAttribute, String startingWeaponId, String startingArmorId) {
        this.baseHp = baseHp;
        this.dominantAttribute = dominantAttribute;
        this.startingWeaponId = startingWeaponId;
        this.startingArmorId = startingArmorId;
    }

    public String getStartingWeaponId() {
        return startingWeaponId;
    }

    public String getStartingArmorId() {
        return startingArmorId;
    }

    public int getBaseHp() {
        return baseHp;
    }

    public Characteristic getDominantAttribute() {
        return dominantAttribute;
    }
}

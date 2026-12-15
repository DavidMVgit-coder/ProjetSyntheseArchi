package hero.domain;

public enum HeroClass {

    WARRIOR(12, "longsword", "chain-mail"),
    RANGER(10, "bow", "leather-armor");

    private final int baseHp;
    private final String startingWeaponId;
    private final String startingArmorId;

    HeroClass(int baseHp, String startingWeaponId, String startingArmorId) {
        this.baseHp = baseHp;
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

}

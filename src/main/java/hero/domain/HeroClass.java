package hero.domain;

public enum HeroClass {

    WARRIOR(12, Characteristic.STRENGTH),
    RANGER(10, Characteristic.DEXTERITY);

    private final int baseHp;
    private final Characteristic dominantAttribute;

    HeroClass(int baseHp, Characteristic dominantAttribute) {
        this.baseHp = baseHp;
        this.dominantAttribute = dominantAttribute;
    }

    public int getBaseHp() {
        return baseHp;
    }

    public Characteristic getDominantAttribute() {
        return dominantAttribute;
    }
}

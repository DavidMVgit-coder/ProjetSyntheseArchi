package api.hero;

public record CreateHeroRequest(
        String name,
        String species,
        String heroClass,
        Abilities abilities) {

    public record Abilities(
            Integer strength,
            Integer dexterity,
            Integer constitution,
            Integer intelligence,
            Integer wisdom,
            Integer charisma) {
    }
}


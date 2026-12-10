package api.hero;

public record HeroSummaryResponse(
        String id,
        String name,
        String species,
        String heroClass,
        int level) {
}

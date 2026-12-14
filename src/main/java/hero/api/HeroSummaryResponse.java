package hero.api;

import hero.application.HeroOutput;

public record HeroSummaryResponse(
        String id,
        String name,
        String species,
        String heroClass,
        int level) {

    public static HeroSummaryResponse from(HeroOutput output) {
        return new HeroSummaryResponse(
                output.id(),
                output.name(),
                output.species(),
                output.heroClass(),
                output.level());
    }
}
package hero.api;

import hero.application.HeroOutput;

import java.util.LinkedHashMap;
import java.util.Map;

public final class HeroResponseMapper {

    public HeroResponse toResponse(HeroOutput output) {
        Map<String, HeroResponse.Ability> abilities = new LinkedHashMap<>();
        output.abilities().forEach((name, ability) ->
                abilities.put(name, new HeroResponse.Ability(ability.score(), ability.modifier())));
        return new HeroResponse(
                output.id(),
                output.playerId(),
                output.name(),
                output.species(),
                output.heroClass(),
                output.level(),
                output.experience(),
                abilities,
                new HeroResponse.HitPoints(output.currentHitPoints(), output.maxHitPoints()),
                item(output.weapon()),
                item(output.armor()),
                output.inventory().stream().map(HeroResponseMapper::item).toList());
    }

    private static HeroResponse.Item item(HeroOutput.Item item) {
        return item == null ? null : new HeroResponse.Item(item.id(), item.name());
    }
}

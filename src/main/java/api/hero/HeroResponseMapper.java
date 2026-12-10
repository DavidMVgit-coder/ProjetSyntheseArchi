package api.hero;

import application.HeroSheetOutput;
import application.HeroSummaryOutput;

public final class HeroResponseMapper {

    public HeroSheetResponse toSheet(HeroSheetOutput output) {
        return new HeroSheetResponse(
                output.id(),
                output.name(),
                output.species(),
                output.heroClass(),
                output.level(),
                output.experience(),
                new HeroSheetResponse.Abilities(
                        ability(output.abilities().strength()),
                        ability(output.abilities().dexterity()),
                        ability(output.abilities().constitution()),
                        ability(output.abilities().intelligence()),
                        ability(output.abilities().wisdom()),
                        ability(output.abilities().charisma())),
                points(output.hitPoints()),
                points(output.mana()),
                output.weapon() == null ? null
                        : new HeroSheetResponse.Weapon(output.weapon().name(), output.weapon().damage()),
                output.armor() == null ? null
                        : new HeroSheetResponse.Armor(output.armor().name(), output.armor().type(),
                        output.armor().protection()),
                output.inventory().stream()
                        .map(item -> new HeroSheetResponse.InventoryItem(item.name()))
                        .toList());
    }

    public HeroSummaryResponse toSummary(HeroSummaryOutput output) {
        return new HeroSummaryResponse(output.id(), output.name(), output.species(), output.heroClass(),
                output.level());
    }

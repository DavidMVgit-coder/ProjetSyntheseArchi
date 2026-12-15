package hero.api;

import hero.application.InvalidHeroInputException;
import hero.application.createHero.CreateHeroCommand;

public final class CreateHeroRequestMapper {
    public CreateHeroCommand toCommand(CreateHeroRequest request) {
        if (request == null || request.abilities() == null) {
            throw new InvalidHeroInputException("Les caractéristiques abilities sont obligatoires.");
        }
        var a = request.abilities();
        if (a.strength() == null || a.dexterity() == null || a.constitution() == null
                || a.intelligence() == null || a.wisdom() == null || a.charisma() == null) {
            throw new InvalidHeroInputException("Les six caractéristiques sont obligatoires.");
        }
        return new CreateHeroCommand(request.name(), request.species(), request.heroClass(),
                a.strength(), a.dexterity(), a.constitution(), a.intelligence(), a.wisdom(), a.charisma());
    }
}

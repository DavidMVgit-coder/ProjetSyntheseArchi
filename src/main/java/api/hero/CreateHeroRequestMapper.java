package api.hero;

import application.CreateHero.CreateHeroCommand;
import application.InvalidHeroInputException;

import java.util.UUID;

public final class CreateHeroRequestMapper {

    public CreateHeroCommand toCommand(UUID playerId, CreateHeroRequest request) {
        if (request == null) {
            throw new InvalidHeroInputException("Le corps de la requête est obligatoire.");
        }
        if (request.abilities() == null) {
            throw new InvalidHeroInputException("Le champ 'abilities' est obligatoire.");
        }

        CreateHeroRequest.Abilities abilities = request.abilities();
        return new CreateHeroCommand(
                playerId,
                request.name(),
                request.species(),
                request.heroClass(),
                abilities.strength(),
                abilities.dexterity(),
                abilities.constitution(),
                abilities.intelligence(),
                abilities.wisdom(),
                abilities.charisma());
    }
}

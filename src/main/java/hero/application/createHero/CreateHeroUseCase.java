package hero.application.createHero;

import hero.application.HeroOutput;
import hero.application.HeroOutputMapper;
import hero.application.InvalidHeroInputException;
import hero.application.port.HeroRepository;
import hero.application.port.EquipmentCatalog;
import hero.domain.Equipment;
import hero.domain.Characteristic;
import hero.domain.Hero;
import hero.domain.HeroClass;
import hero.domain.HeroFactory;
import hero.domain.HeroName;
import hero.domain.Species;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class CreateHeroUseCase {

    private final HeroRepository repository;
    private final EquipmentCatalog equipmentCatalog;
    private final HeroOutputMapper outputMapper = new HeroOutputMapper();

    public CreateHeroUseCase(HeroRepository repository, EquipmentCatalog equipmentCatalog) {
        this.repository = Objects.requireNonNull(repository);
        this.equipmentCatalog = Objects.requireNonNull(equipmentCatalog, "Le catalogue d’équipements est obligatoire.");
    }

    public HeroOutput execute(CreateHeroCommand command, UUID ownerId) {
        Objects.requireNonNull(ownerId, "Le joueur authentifié est obligatoire.");
        return create(command, ownerId);
    }
    private HeroOutput create(CreateHeroCommand command, UUID ownerId) {
        if (command == null) {
            throw new InvalidHeroInputException("Le corps de la requête est obligatoire.");
        }
        HeroName name = new HeroName(command.name());
        Species species = parseEnum(command.species(), Species.class, "species");
        HeroClass heroClass = parseEnum(command.heroClass(), HeroClass.class, "heroClass");
        if (heroClass != HeroClass.WARRIOR && heroClass != HeroClass.RANGER) {
            throw new InvalidHeroInputException("La classe doit être WARRIOR ou RANGER.");
        }

        Map<Characteristic, Integer> baseValues = new EnumMap<>(Characteristic.class);
        baseValues.put(Characteristic.STRENGTH, command.strength());
        baseValues.put(Characteristic.DEXTERITY, command.dexterity());
        baseValues.put(Characteristic.CONSTITUTION, command.constitution());
        baseValues.put(Characteristic.INTELLIGENCE, command.intelligence());
        baseValues.put(Characteristic.WISDOM, command.wisdom());
        baseValues.put(Characteristic.CHARISMA, command.charisma());

        Hero hero = HeroFactory.createHeroLevel1(ownerId, name, species, heroClass, baseValues);
            String weapon = heroClass == HeroClass.WARRIOR ? "longsword" : "bow";
            String armor = heroClass == HeroClass.WARRIOR ? "chain-mail" : "leather-armor";
            Equipment startingWeapon = equipmentCatalog.findById(weapon).orElseThrow(() -> new IllegalStateException("Arme initiale introuvable : " + weapon));
            Equipment startingArmor = equipmentCatalog.findById(armor).orElseThrow(() -> new IllegalStateException("Armure initiale introuvable : " + armor));
            hero.addToInventory(weapon);
            hero.addToInventory(armor);
            hero.equipWeapon(startingWeapon);
            hero.equipArmor(startingArmor);
        repository.create(hero);
        return outputMapper.toOutput(hero);
    }

    private static <E extends Enum<E>> E parseEnum(String value, Class<E> enumType, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidHeroInputException("Le champ '" + field + "' est obligatoire.");
        }

        try {
            return Enum.valueOf(enumType, value.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new InvalidHeroInputException(
                    "La valeur '" + value + "' n'est pas valide pour le champ '" + field + "'.");
        }
    }
}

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
    private final HeroOutputMapper outputMapper;

    public CreateHeroUseCase(HeroRepository repository, EquipmentCatalog equipmentCatalog) {
        this.repository = Objects.requireNonNull(repository);
        this.equipmentCatalog = Objects.requireNonNull(equipmentCatalog, "Le catalogue d’équipements est obligatoire.");
        this.outputMapper = new HeroOutputMapper(equipmentCatalog);
    }

    public HeroOutput execute(CreateHeroCommand command, UUID ownerId) {
        Objects.requireNonNull(ownerId, "Le joueur authentifié est obligatoire.");
        if (command == null) {
            throw new InvalidHeroInputException("Le corps de la requête est obligatoire.");
        }
        if (command.name() == null) {
            throw new InvalidHeroInputException("Le champ 'name' est obligatoire.");
        }
        HeroName name = new HeroName(command.name());
        Species species = parseEnum(command.species(), Species.class, "species");
        HeroClass heroClass = parseEnum(command.heroClass(), HeroClass.class, "heroClass");

        Hero hero = HeroFactory.createHeroLevel1(ownerId, name, species, heroClass, abilitiesOf(command));
        equipStartingGear(hero, heroClass);
        repository.create(hero);
        return outputMapper.toOutput(hero);
    }

    private static Map<Characteristic, Integer> abilitiesOf(CreateHeroCommand command) {
        Map<Characteristic, Integer> abilities = new EnumMap<>(Characteristic.class);
        abilities.put(Characteristic.STRENGTH, command.strength());
        abilities.put(Characteristic.DEXTERITY, command.dexterity());
        abilities.put(Characteristic.CONSTITUTION, command.constitution());
        abilities.put(Characteristic.INTELLIGENCE, command.intelligence());
        abilities.put(Characteristic.WISDOM, command.wisdom());
        abilities.put(Characteristic.CHARISMA, command.charisma());
        return abilities;
    }

    private void equipStartingGear(Hero hero, HeroClass heroClass) {
        Equipment weapon = startingEquipment(heroClass.getStartingWeaponId());
        Equipment armor = startingEquipment(heroClass.getStartingArmorId());
        hero.addToInventory(weapon.id());
        hero.addToInventory(armor.id());
        hero.equipWeapon(weapon);
        hero.equipArmor(armor);
    }

    private Equipment startingEquipment(String equipmentId) {
        return equipmentCatalog.findById(equipmentId)
                .orElseThrow(() -> new IllegalStateException("Équipement de départ introuvable : " + equipmentId));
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

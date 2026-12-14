package hero.domain;

import hero.domain.exception.EquipmentNotAllowedException;
import hero.domain.exception.HeroInventoryFullException;
import hero.domain.exception.ItemNotInInventoryException;
import hero.domain.exception.ItemNotUsableException;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class Hero {

    private static final int MIN_HP_GAIN_PER_LEVEL = 1;
    private static final int LEVEL_UP_BASE_HP_DIVISOR = 2;
    private static final int INVENTORY_CAPACITY = 10;

    private final UUID heroId;
    private final UUID ownerId;
    private final HeroName name;
    private final Species species;
    private final HeroClass heroClass;
    private final CharacteristicSet characteristics;
    private HealthPoints healthPoints;
    private ManaPoints manaPoints;
    private Progression progression;
    private final List<InventoryEntry> inventory = new ArrayList<>();
    private String weaponId;
    private String armorId;

    public Hero(UUID ownerId, HeroName name, Species species, HeroClass heroClass, CharacteristicSet characteristics,
                HealthPoints healthPoints, ManaPoints manaPoints, Progression progression)
    {
        this.heroId = UUID.randomUUID();
        this.ownerId = ownerId;
        this.name = Objects.requireNonNull(name);
        this.species = Objects.requireNonNull(species);
        this.heroClass = Objects.requireNonNull(heroClass);
        this.characteristics = Objects.requireNonNull(characteristics);
        this.healthPoints = Objects.requireNonNull(healthPoints);
        this.manaPoints = Objects.requireNonNull(manaPoints);
        this.progression = Objects.requireNonNull(progression);
    }

    public synchronized void takeDamage(int damage) {
        healthPoints = healthPoints.takeDamage(damage);
    }

    public synchronized void heal(int amount) {
        healthPoints = healthPoints.heal(amount);
    }

    public synchronized boolean isUnconscious() {
        return healthPoints.isUnconscious();
    }

    public synchronized boolean canCastSpell(int manaCost) {
        return manaPoints.canCast(manaCost);
    }

    public synchronized void consumeMana(int manaCost) {
        manaPoints = manaPoints.consume(manaCost);
    }

    public synchronized void regenerateMana(int amount) {
        manaPoints = manaPoints.regenerate(amount);
    }

    public synchronized void rest() {
        healthPoints = healthPoints.restoreFully();
        manaPoints = manaPoints.restoreFully();
    }

    public synchronized ExperienceGain rewardElimination() {
        return gainExperience(Progression.EXPERIENCE_PER_ELIMINATION);
    }

    public synchronized ExperienceGain gainExperience(int experiencePoints) {
        Progression previous = progression;
        progression = previous.gainExperience(experiencePoints);
        int levelsGained = progression.getLevel() - previous.getLevel();

        int hitPointsGained = levelsGained * calculateHpGainPerLevel();
        healthPoints = healthPoints.increaseMaximum(hitPointsGained);

        return new ExperienceGain(experiencePoints, levelsGained, hitPointsGained, progression.getLevel());
    }

    private int calculateHpGainPerLevel() {
        int constitutionModifier = characteristics.getModifier(Characteristic.CONSTITUTION);

        return Math.max(MIN_HP_GAIN_PER_LEVEL,
                (heroClass.getBaseHp() / LEVEL_UP_BASE_HP_DIVISOR) + constitutionModifier);
    }

    public boolean isOwnedBy(UUID playerId) {
        return ownerId != null && ownerId.equals(playerId);
    }

    public void addToInventory(String equipmentId) {
        Objects.requireNonNull(equipmentId, "L'identifiant de l'équipement est obligatoire.");
        addInventoryEntry(new InventoryEntry(equipmentId, true));
    }

    public void addItemToInventory(String itemName) {
        Objects.requireNonNull(itemName, "Le nom de l'objet est obligatoire.");
        addInventoryEntry(new InventoryEntry(itemName, false));
    }

    private synchronized void addInventoryEntry(InventoryEntry entry) {
        if (inventory.size() >= INVENTORY_CAPACITY) {
            throw new HeroInventoryFullException();
        }
        inventory.add(entry);
    }

    public synchronized int useItem(Equipment item, Dice dice) {
        Objects.requireNonNull(item, "L'équipement est obligatoire.");
        Objects.requireNonNull(dice, "Les dés sont obligatoires.");

        InventoryEntry entry = new InventoryEntry(item.id(), true);
        if (!inventory.contains(entry)) {
            throw new ItemNotInInventoryException(item.id());
        }
        if (item.type() != EquipmentType.POTION) {
            throw new ItemNotUsableException(item.id());
        }

        int before = healthPoints.getCurrent();
        healthPoints = healthPoints.heal(HealingPotion.rollHealing(dice));
        inventory.remove(entry);

        return healthPoints.getCurrent() - before;
    }

    public synchronized void equipWeapon(Equipment equipment) {
        checkCanEquip(equipment, EquipmentType.WEAPON);
        weaponId = equipment.id();
    }

    public synchronized void equipArmor(Equipment equipment) {
        checkCanEquip(equipment, EquipmentType.ARMOR);
        armorId = equipment.id();
    }

    private synchronized void checkCanEquip(Equipment equipment, EquipmentType expectedType) {
        Objects.requireNonNull(equipment, "L'équipement est obligatoire.");

        if (!inventory.contains(new InventoryEntry(equipment.id(), true))) {
            throw new ItemNotInInventoryException(equipment.id());
        }

        if (equipment.type() != expectedType) {
            throw new EquipmentNotAllowedException(
                    "L'équipement '" + equipment.id() + "' n'est pas du type " + expectedType + ".");
        }

        if (!EquipmentRules.canUse(heroClass, equipment.id())) {
            throw new EquipmentNotAllowedException(
                    "La classe " + heroClass + " ne peut pas utiliser l'équipement '" + equipment.id() + "'.");
        }
    }

    public synchronized int getArmorClass() {
        int dexterityModifier = characteristics.getModifier(Characteristic.DEXTERITY);
        if ("chain-mail".equals(armorId)) {
            return 16;
        }
        if ("leather-armor".equals(armorId)) {
            return 11 + dexterityModifier;
        }
        return 10 + dexterityModifier;
    }

    public synchronized List<String> getInventory() {
        return inventory.stream().map(InventoryEntry::value).toList();
    }

    public synchronized Optional<String> getWeaponId() {
        return Optional.ofNullable(weaponId);
    }

    public synchronized Optional<String> getArmorId() {
        return Optional.ofNullable(armorId);
    }

    public Optional<UUID> getOwnerId() {
        return Optional.ofNullable(ownerId);
    }

    public UUID getHeroId() {
        return heroId;
    }

    public HeroName getName() {
        return name;
    }

    public Species getSpecies() {
        return species;
    }

    public HeroClass getHeroClass() {
        return heroClass;
    }

    public CharacteristicSet getCharacteristics() {
        return characteristics;
    }

    public synchronized HealthPoints getHealthPoints() {
        return healthPoints;
    }

    public synchronized ManaPoints getManaPoints() {
        return manaPoints;
    }

    public synchronized Progression getProgression() {
        return progression;
    }

    @Override
    public synchronized String toString() {
        return name + " (Niveau " + progression.getLevel() + " " + heroClass + " " + species + ") — "
                + healthPoints + ", " + manaPoints;
    }

    private record InventoryEntry(String value, boolean equipment) {
    }
}

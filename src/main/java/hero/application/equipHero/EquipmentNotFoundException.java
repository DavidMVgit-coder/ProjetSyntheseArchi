package hero.application.equipHero;

public class EquipmentNotFoundException extends RuntimeException {

    public EquipmentNotFoundException(String equipmentId) {
        super("L'équipement '" + equipmentId + "' n'existe pas dans le catalogue.");
    }
}

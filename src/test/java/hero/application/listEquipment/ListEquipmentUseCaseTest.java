package hero.application.listEquipment;

import hero.application.EquipmentOutput;
import hero.application.port.EquipmentCatalog;
import hero.domain.ArmorCategory;
import hero.domain.Characteristic;
import hero.domain.Equipment;
import hero.domain.EquipmentType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListEquipmentUseCaseTest {

    private final EquipmentCatalog catalog = mock(EquipmentCatalog.class);
    private final ListEquipmentUseCase useCase = new ListEquipmentUseCase(catalog);

    @Test
    void returnsTheIdNameAndTypeOfEveryEquipment() {
        when(catalog.findAll()).thenReturn(List.of(
                new Equipment("dagger", "Dague", EquipmentType.WEAPON),
                new Equipment("leather-armor", "Armure de cuir", EquipmentType.ARMOR),
                new Equipment("healing-potion", "Potion de soin", EquipmentType.POTION)));

        assertEquals(List.of(
                new EquipmentOutput("dagger", "Dague", "WEAPON"),
                new EquipmentOutput("leather-armor", "Armure de cuir", "ARMOR"),
                new EquipmentOutput("healing-potion", "Potion de soin", "POTION")), useCase.execute());
    }

    @Test
    void returnsTheDetailsSpecificToEachEquipmentType() {
        when(catalog.findAll()).thenReturn(List.of(
                Equipment.weapon("longsword", "Épée longue", "1d8", Characteristic.STRENGTH),
                Equipment.armor("leather-armor", "Armure de cuir", ArmorCategory.LIGHT, 11, Characteristic.DEXTERITY),
                Equipment.armor("chain-mail", "Armure de mailles", ArmorCategory.HEAVY, 16, null),
                Equipment.potion("healing-potion", "Potion de soin", "2d4 + 2")));

        assertEquals(List.of(
                new EquipmentOutput("longsword", "Épée longue", "WEAPON", "1d8", "STRENGTH", null, null, null),
                new EquipmentOutput("leather-armor", "Armure de cuir", "ARMOR", null, "DEXTERITY", "LIGHT", 11, null),
                new EquipmentOutput("chain-mail", "Armure de mailles", "ARMOR", null, null, "HEAVY", 16, null),
                new EquipmentOutput("healing-potion", "Potion de soin", "POTION", null, null, null, null,
                        "2d4 + 2")), useCase.execute());
    }

    @Test
    void returnsAnEmptyListWhenTheCatalogIsEmpty() {
        when(catalog.findAll()).thenReturn(List.of());

        assertTrue(useCase.execute().isEmpty());
    }
}

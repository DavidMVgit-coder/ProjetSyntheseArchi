package hero.application.listEquipment;

import hero.application.EquipmentOutput;
import hero.application.port.EquipmentCatalog;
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
    void returnsAnEmptyListWhenTheCatalogIsEmpty() {
        when(catalog.findAll()).thenReturn(List.of());

        assertTrue(useCase.execute().isEmpty());
    }
}

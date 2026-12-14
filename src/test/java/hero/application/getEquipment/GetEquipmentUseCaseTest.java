package hero.application.getEquipment;

import hero.application.EquipmentOutput;
import hero.application.equipHero.EquipmentNotFoundException;
import hero.application.port.EquipmentCatalog;
import hero.domain.Equipment;
import hero.domain.EquipmentType;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetEquipmentUseCaseTest {

    private final EquipmentCatalog catalog = mock(EquipmentCatalog.class);
    private final GetEquipmentUseCase useCase = new GetEquipmentUseCase(catalog);

    @Test
    void returnsTheIdNameAndTypeOfAnExistingEquipment() {
        when(catalog.findById("dagger")).thenReturn(Optional.of(new Equipment("dagger", "Dague", EquipmentType.WEAPON)));

        assertEquals(new EquipmentOutput("dagger", "Dague", "WEAPON"), useCase.execute("dagger"));
    }

    @Test
    void rejectsAnUnknownEquipmentId() {
        when(catalog.findById("unknown")).thenReturn(Optional.empty());

        EquipmentNotFoundException exception = assertThrows(EquipmentNotFoundException.class,
                () -> useCase.execute("unknown"));

        assertEquals("L'équipement 'unknown' n'existe pas dans le catalogue.", exception.getMessage());
    }
}

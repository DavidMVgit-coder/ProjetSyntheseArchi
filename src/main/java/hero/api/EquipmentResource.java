package hero.api;

import hero.application.listEquipment.ListEquipmentUseCase;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

@Path("/equipment")
@Produces(MediaType.APPLICATION_JSON)
public final class EquipmentResource {

    private final ListEquipmentUseCase listEquipmentUseCase;

    @Inject
    public EquipmentResource(ListEquipmentUseCase listEquipmentUseCase) {
        this.listEquipmentUseCase = listEquipmentUseCase;
    }

    @GET
    public List<EquipmentResponse> listEquipment() {
        return listEquipmentUseCase.execute().stream()
                .map(EquipmentResponse::from)
                .toList();
    }
}

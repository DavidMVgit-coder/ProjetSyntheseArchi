package hero.api;

import api.security.AuthenticatedPlayer;
import hero.application.getEquipment.GetEquipmentUseCase;
import hero.application.listEquipment.ListEquipmentUseCase;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;

import java.util.List;

@Path("/equipment")
@Produces(MediaType.APPLICATION_JSON)
public final class EquipmentResource {

    private final ListEquipmentUseCase listEquipmentUseCase;
    private final GetEquipmentUseCase getEquipmentUseCase;

    @Inject
    public EquipmentResource(ListEquipmentUseCase listEquipmentUseCase, GetEquipmentUseCase getEquipmentUseCase) {
        this.listEquipmentUseCase = listEquipmentUseCase;
        this.getEquipmentUseCase = getEquipmentUseCase;
    }

    @GET
    public List<EquipmentResponse> listEquipment(@Context SecurityContext securityContext) {
        AuthenticatedPlayer.idFrom(securityContext);
        return listEquipmentUseCase.execute().stream()
                .map(EquipmentResponse::from)
                .toList();
    }

    @GET
    @Path("/{equipmentId}")
    public EquipmentResponse getById(@PathParam("equipmentId") String equipmentId,
            @Context SecurityContext securityContext) {
        AuthenticatedPlayer.idFrom(securityContext);
        return EquipmentResponse.from(getEquipmentUseCase.execute(equipmentId));
    }
}

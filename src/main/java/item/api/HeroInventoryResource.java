package item.api;

import api.security.AuthenticatedPlayer;
import hero.api.HeroResponse;
import hero.api.HeroResponseMapper;
import hero.application.HeroOutput;
import item.application.addItemToInventory.AddItemToInventoryUseCase;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

import java.util.UUID;

@Path("/heroes/{heroId}/inventory")
@Produces(MediaType.APPLICATION_JSON)
public final class HeroInventoryResource {

    private final AddItemToInventoryUseCase addItemToInventory;
    private final HeroResponseMapper responseMapper = new HeroResponseMapper();

    @Inject
    public HeroInventoryResource(AddItemToInventoryUseCase addItemToInventory) {
        this.addItemToInventory = addItemToInventory;
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response addItem(@PathParam("heroId") String heroId, AddItemRequest request,
                            @Context SecurityContext securityContext) {
        UUID playerId = AuthenticatedPlayer.idFrom(securityContext);
        String equipmentId = request == null ? null : request.equipmentId();
        HeroOutput output = addItemToInventory.execute(heroId, equipmentId, playerId);
        HeroResponse response = responseMapper.toResponse(output);
        return Response.status(Response.Status.CREATED).entity(response).build();
    }

    public record AddItemRequest(String equipmentId) {
    }
}

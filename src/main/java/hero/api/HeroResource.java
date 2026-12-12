package hero.api;

import hero.application.HeroOutput;
import hero.application.createHero.CreateHeroCommand;
import hero.application.createHero.CreateHeroUseCase;
import hero.application.equipHero.EquipHeroUseCase;
import hero.application.getHero.GetHeroUseCase;
import hero.application.listHeroes.ListHeroesUseCase;
import hero.application.useItem.UseItemOutput;
import hero.application.useItem.UseItemUseCase;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotAuthorizedException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;
import java.util.*;
import java.net.URI;
import java.security.Principal;
import java.util.List;
import java.util.UUID;

@Path("/heroes")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class HeroResource {

    private final CreateHeroUseCase createHeroUseCase;
    private final GetHeroUseCase getHeroUseCase;
    private final ListHeroesUseCase listHeroesUseCase;
    private final EquipHeroUseCase equipHeroUseCase;
    private final UseItemUseCase useItemUseCase;
    private final CreateHeroRequestMapper requestMapper;
    private final HeroResponseMapper responseMapper;

    @Inject
    public HeroResource(
            CreateHeroUseCase createHeroUseCase,
            GetHeroUseCase getHeroUseCase,
            ListHeroesUseCase listHeroesUseCase,
            EquipHeroUseCase equipHeroUseCase,
            UseItemUseCase useItemUseCase) {
        this.createHeroUseCase = createHeroUseCase;
        this.getHeroUseCase = getHeroUseCase;
        this.listHeroesUseCase = listHeroesUseCase;
        this.equipHeroUseCase = equipHeroUseCase;
        this.useItemUseCase = useItemUseCase;
        this.requestMapper = new CreateHeroRequestMapper();
        this.responseMapper = new HeroResponseMapper();
    }

    @POST
    public Response create(CreateHeroRequest request, @Context UriInfo uriInfo) {
        CreateHeroCommand command = requestMapper.toCommand(request);
        HeroOutput created = createHeroUseCase.execute(command);
        HeroResponse response = responseMapper.toResponse(created);
        URI location = uriInfo.getAbsolutePathBuilder().path(created.id()).build();
        return Response.created(location).entity(response).build();
    }

    @GET
    public List<HeroResponse> listHeroes(@Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        return listHeroesUseCase.execute(playerId).stream()
                .map(responseMapper::toResponse)
                .toList();
    }

    @GET
    @Path("/{heroId}")
    public HeroResponse getById(
            @PathParam("heroId") String heroId,
            @Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        return responseMapper.toResponse(getHeroUseCase.execute(heroId, playerId));
    }

    @POST
    @Path("/{heroId}/weapon")
    public HeroResponse equipWeapon(
            @PathParam("heroId") String heroId,
            EquipRequest request,
            @Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        String equipmentId = request == null ? null : request.equipmentId();
        return responseMapper.toResponse(equipHeroUseCase.equipWeapon(heroId, equipmentId, playerId));
    }

    @POST
    @Path("/{heroId}/armor")
    public HeroResponse equipArmor(
            @PathParam("heroId") String heroId,
            EquipRequest request,
            @Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        String equipmentId = request == null ? null : request.equipmentId();
        return responseMapper.toResponse(equipHeroUseCase.equipArmor(heroId, equipmentId, playerId));
    }

    @POST
    @Path("/{heroId}/items/use")
    public UseItemResponse useItem(
            @PathParam("heroId") String heroId,
            UseItemRequest request,
            @Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        String itemName = request == null ? null : request.itemName();
        UseItemOutput output = useItemUseCase.execute(heroId, itemName, playerId);
        return UseItemResponse.from(output);
    }

    private static UUID authenticatedPlayerId(SecurityContext securityContext) {
        if (securityContext == null) {
            throw new NotAuthorizedException("Bearer");
        }
        Principal principal = securityContext.getUserPrincipal();
        if (principal == null || principal.getName() == null) {
            throw new NotAuthorizedException("Bear");
        }
        try {
            return UUID.fromString(principal.getName());
        } catch (IllegalArgumentException exception) {
            throw new NotAuthorizedException("Bearer");
        }
    }
}
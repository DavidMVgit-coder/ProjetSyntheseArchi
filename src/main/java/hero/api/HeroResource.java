package hero.api;

import hero.application.HeroOutput;
import hero.application.InvalidHeroInputException;
import hero.application.createHero.CreateHeroUseCase;
import hero.application.equipHero.EquipHeroUseCase;
import hero.application.getHero.GetHeroUseCase;
import hero.application.listHeroes.ListHeroesUseCase;
import hero.application.unequipHero.UnequipHeroUseCase;
import hero.application.useItem.UseItemUseCase;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotAuthorizedException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@Path("/heroes")
@Produces(MediaType.APPLICATION_JSON)
public class HeroResource {

    private final ListHeroesUseCase listHeroesUseCase;
    private final CreateHeroUseCase createHeroUseCase;
    private final GetHeroUseCase getHeroUseCase;
    private final EquipHeroUseCase equipHeroUseCase;
    private final UnequipHeroUseCase unequipHeroUseCase;
    private final UseItemUseCase useItemUseCase;
    private final CreateHeroRequestMapper requestMapper;
    private final HeroResponseMapper responseMapper;

    @Inject
    public HeroResource(CreateHeroUseCase createHeroUseCase, GetHeroUseCase getHeroUseCase,
                        EquipHeroUseCase equipHeroUseCase, UnequipHeroUseCase unequipHeroUseCase,
                        UseItemUseCase useItemUseCase, ListHeroesUseCase listHeroesUseCase) {
        this.createHeroUseCase = createHeroUseCase;
        this.getHeroUseCase = getHeroUseCase;
        this.equipHeroUseCase = equipHeroUseCase;
        this.unequipHeroUseCase = unequipHeroUseCase;
        this.useItemUseCase = useItemUseCase;
        this.listHeroesUseCase = listHeroesUseCase;
        this.requestMapper = new CreateHeroRequestMapper();
        this.responseMapper = new HeroResponseMapper();
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response create(CreateHeroRequest request, @Context UriInfo uriInfo,
                           @Context SecurityContext securityContext) {
        UUID ownerId = authenticatedPlayerId(securityContext);
        HeroOutput output = createHeroUseCase.execute(requestMapper.toCommand(request), ownerId);
        HeroResponse response = responseMapper.toResponse(output);
        return Response.created(uriInfo.getAbsolutePathBuilder()
                        .path("/{id}")
                        .build(response.id()))
                .entity(response)
                .build();
    }

    @GET
    public List<HeroSummaryResponse> listHeroes(@Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        return listHeroesUseCase.execute(playerId).stream()
                .map(HeroSummaryResponse::from)
                .toList();
    }

    @GET
    @Path("/{id}")
    public HeroResponse getById(@PathParam("id") String id,
                                @Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        return responseMapper.toResponse(getHeroUseCase.execute(id, playerId));
    }

    @PUT
    @Path("/{id}/weapon")
    @Consumes(MediaType.APPLICATION_JSON)
    public HeroResponse equipWeapon(@PathParam("id") UUID heroId, EquipRequest request,
                                    @Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        String equipmentId = requiredEquipmentId(request == null ? null : request.equipmentId());
        return responseMapper.toResponse(equipHeroUseCase.equipWeapon(heroId, equipmentId, playerId));
    }

    @PUT
    @Path("/{id}/armor")
    @Consumes(MediaType.APPLICATION_JSON)
    public HeroResponse equipArmor(@PathParam("id") UUID heroId, EquipRequest request,
                                   @Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        String equipmentId = requiredEquipmentId(request == null ? null : request.equipmentId());
        return responseMapper.toResponse(equipHeroUseCase.equipArmor(heroId, equipmentId, playerId));
    }

    @DELETE
    @Path("/{id}/weapon")
    public HeroResponse unequipWeapon(@PathParam("id") UUID heroId, @Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        return responseMapper.toResponse(unequipHeroUseCase.unequipWeapon(heroId, playerId));
    }

    @DELETE
    @Path("/{id}/armor")
    public HeroResponse unequipArmor(@PathParam("id") UUID heroId, @Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        return responseMapper.toResponse(unequipHeroUseCase.unequipArmor(heroId, playerId));
    }

    @POST
    @Path("/{id}/item-uses")
    @Consumes(MediaType.APPLICATION_JSON)
    public UseItemResponse useItem(@PathParam("id") UUID heroId, UseItemRequest request,
                                   @Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        String equipmentId = requiredEquipmentId(request == null ? null : request.equipmentId());
        return UseItemResponse.from(useItemUseCase.execute(heroId, equipmentId, playerId));
    }

    private String requiredEquipmentId(String equipmentId) {
        if (equipmentId == null || equipmentId.isBlank()) {
            throw new InvalidHeroInputException("Le champ equipmentId est obligatoire.");
        }
        return equipmentId;
    }

    private UUID authenticatedPlayerId(SecurityContext securityContext) {
        Principal principal = securityContext == null ? null : securityContext.getUserPrincipal();
        if (principal == null || principal.getName() == null) {
            throw new NotAuthorizedException("Bearer");
        }
        try {
            return UUID.fromString(principal.getName());
        } catch (IllegalArgumentException exception) {
            throw new NotAuthorizedException("Bearer");
        }
    }
}

package hero.api;
import java.util.*;
import hero.application.HeroOutput;
import hero.application.createHero.CreateHeroUseCase;
import hero.application.equipHero.EquipHeroUseCase;
import hero.application.getHero.GetHeroUseCase;
import hero.application.useItem.UseItemUseCase;
import hero.application.listHeroes.ListHeroesUseCase;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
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
import java.util.UUID;

@Path("/heroes")
@Produces(MediaType.APPLICATION_JSON)
public class HeroResource {
    private final ListHeroesUseCase listHeroesUseCase;
    private final CreateHeroUseCase createHeroUseCase;
    private final GetHeroUseCase getHeroUseCase;
    private final EquipHeroUseCase equipHeroUseCase;
    private final UseItemUseCase useItemUseCase;
    private final CreateHeroRequestMapper requestMapper;
    private final HeroResponseMapper responseMapper;

    @Inject
    public HeroResource(CreateHeroUseCase createHeroUseCase, GetHeroUseCase getHeroUseCase,
            EquipHeroUseCase equipHeroUseCase, UseItemUseCase useItemUseCase,ListHeroesUseCase listHeroesUseCase ) {
        this.createHeroUseCase = createHeroUseCase;
        this.getHeroUseCase = getHeroUseCase;
        this.equipHeroUseCase = equipHeroUseCase;
        this.useItemUseCase = useItemUseCase;
        this.requestMapper = new CreateHeroRequestMapper();
        this.responseMapper = new HeroResponseMapper();
        this.listHeroesUseCase = listHeroesUseCase;
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response create(CreateHeroRequest request, @Context UriInfo uriInfo) {
        HeroOutput output = createHeroUseCase.execute(requestMapper.toCommand(request));
        HeroResponse response = responseMapper.toResponse(output);
        return Response.created(uriInfo.getAbsolutePathBuilder()
                .path("/{id}")
                .build(response.id()))
                .entity(response)
                .build();
    }

    @GET
    @Path("/{id}")
    public HeroResponse getById(@PathParam("id") String id) {
        return responseMapper.toResponse(getHeroUseCase.execute(id));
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

    @POST
    @Path("/{id}/item-uses")
    @Consumes(MediaType.APPLICATION_JSON)
    public UseItemResponse useItem(@PathParam("id") UUID heroId, UseItemRequest request,
            @Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        String equipmentId = requiredEquipmentId(request == null ? null : request.equipmentId());
        return UseItemResponse.from(useItemUseCase.execute(heroId, equipmentId, playerId));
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
    public HeroResponse getById(@PathParam("heroId") String heroId,
                                @Context SecurityContext securityContext) {
        UUID playerId = authenticatedPlayerId(securityContext);
        return responseMapper.toResponse(getHeroUseCase.execute(heroId, playerId));
    }

    private String requiredEquipmentId(String equipmentId) {
        if (equipmentId == null || equipmentId.isBlank()) {
            throw new BadRequestException("Le champ equipmentId est obligatoire.");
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

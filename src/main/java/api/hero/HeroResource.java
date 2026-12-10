package api.hero;

import api.auth.AuthenticatedPlayer;
import application.CreateHero.CreateHeroUseCase;
import application.GetHero.GetHeroUseCase;
import application.ListHeroes.ListHeroesUseCase;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

import java.util.List;
import java.util.UUID;


@Path("/heroes")
@Produces(MediaType.APPLICATION_JSON)
public class HeroResource {

    private final CreateHeroUseCase createHeroUseCase;
    private final ListHeroesUseCase listHeroesUseCase;
    private final GetHeroUseCase getHeroUseCase;
    private final CreateHeroRequestMapper requestMapper;
    private final HeroResponseMapper responseMapper;

    @Inject
    public HeroResource(CreateHeroUseCase createHeroUseCase, ListHeroesUseCase listHeroesUseCase,
                        GetHeroUseCase getHeroUseCase) {
        this.createHeroUseCase = createHeroUseCase;
        this.listHeroesUseCase = listHeroesUseCase;
        this.getHeroUseCase = getHeroUseCase;
        this.requestMapper = new CreateHeroRequestMapper();
        this.responseMapper = new HeroResponseMapper();
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response create(CreateHeroRequest request, @Context SecurityContext securityContext) {
        UUID playerId = AuthenticatedPlayer.required(securityContext);
        HeroSheetResponse sheet = responseMapper.toSheet(
                createHeroUseCase.execute(requestMapper.toCommand(playerId, request)));
        return Response.status(Response.Status.CREATED)
                .header(HttpHeaders.LOCATION, "/heroes/" + sheet.id())
                .entity(sheet)
                .build();
    }

    @GET
    public List<HeroSummaryResponse> list(@Context SecurityContext securityContext) {
        UUID playerId = AuthenticatedPlayer.required(securityContext);
        return listHeroesUseCase.execute(playerId).stream()
                .map(responseMapper::toSummary)
                .toList();
    }

    @GET
    @Path("/{heroId}")
    public HeroSheetResponse getById(@PathParam("heroId") String heroId,
                                     @Context SecurityContext securityContext) {
        UUID playerId = AuthenticatedPlayer.required(securityContext);
        return responseMapper.toSheet(getHeroUseCase.execute(playerId, heroId));
    }
}

package game.api;

import api.security.AuthenticatedPlayer;
import game.application.attackHero.AttackHeroUseCase;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;

import java.util.UUID;

@Path("/heroes/{heroId}/attacks")
@Produces(MediaType.APPLICATION_JSON)
public final class HeroAttackResource {

    private final AttackHeroUseCase attackHeroUseCase;

    @Inject
    public HeroAttackResource(AttackHeroUseCase attackHeroUseCase) {
        this.attackHeroUseCase = attackHeroUseCase;
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public AttackResponse attack(@PathParam("heroId") String heroId, AttackRequest request,
            @Context SecurityContext securityContext) {
        UUID playerId = AuthenticatedPlayer.idFrom(securityContext);
        UUID attackerId = parseId(heroId, "heroId");
        UUID targetId = parseId(request == null ? null : request.targetHeroId(), "targetHeroId");
        return AttackResponse.from(attackHeroUseCase.execute(attackerId, targetId, playerId));
    }

    private static UUID parseId(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidAttackRequestException("Le champ " + field + " est obligatoire.");
        }

        String invalidMessage = "Le champ " + field + " doit contenir un UUID valide.";
        UUID id;
        try {
            id = UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new InvalidAttackRequestException(invalidMessage);
        }
        if (!id.toString().equalsIgnoreCase(value)) {
            throw new InvalidAttackRequestException(invalidMessage);
        }
        return id;
    }
}

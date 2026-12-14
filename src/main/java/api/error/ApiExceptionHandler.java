package api.error;

import api.security.AuthenticationRequiredException;
import com.fasterxml.jackson.core.JsonProcessingException;
import game.api.InvalidAttackRequestException;
import game.application.attackHero.AttackHeroUseCase;
import game.application.getGame.GameAccessDeniedException;
import game.application.getGame.GameNotFoundException;
import game.domain.exception.InvalidAttackException;
import hero.application.InvalidHeroInputException;
import hero.application.getHero.HeroNotFoundException;
import hero.application.getHero.InvalidHeroIdException;
import hero.domain.exception.DomainException;
import hero.domain.exception.HeroAlreadyExistsException;
import hero.domain.exception.HeroInventoryFullException;
import item.application.addItemToInventory.AddItemToInventoryUseCase.InvalidItemNameException;
import item.domain.exception.InventoryFullException;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotAuthorizedException;
import hero.application.HeroAccessDeniedException;
import hero.application.equipHero.EquipmentNotFoundException;
import hero.application.useItem.HeroOutOfCombatException;
import hero.domain.exception.EquipmentNotAllowedException;
import hero.domain.exception.ItemNotInInventoryException;
import hero.domain.exception.ItemNotUsableException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lobby.application.ForbiddenActionException;
import lobby.application.LobbyNotFoundException;
import lobby.application.selectHero.HeroInGameException;
import lobby.application.selectHero.UnknownHeroException;
import lobby.domain.exception.GameAlreadyStartedException;
import lobby.domain.exception.LobbyClosedException;
import lobby.domain.exception.LobbyFullException;
import lobby.domain.exception.NotEnoughPlayersException;
import lobby.domain.exception.NotHostException;
import lobby.domain.exception.PlayerAlreadyInOpenLobbyException;
import lobby.domain.exception.PlayerAlreadyMemberException;
import lobby.domain.exception.PlayerNotInLobbyException;
import lobby.domain.exception.PlayersNotReadyException;
import player.application.PlayerNotFoundException;
import player.application.getPlayerProfile.ProfileAccessForbiddenException;
import player.application.login.InvalidCredentialsException;
import player.application.login.InvalidLoginInputException;
import player.domain.exception.EmailAlreadyTakenException;
import player.domain.exception.InvalidPlayerDataException;
import player.domain.exception.PasswordTooShortException;
import player.domain.exception.PseudonymAlreadyTakenException;

import java.time.Instant;
import java.util.logging.Level;
import java.util.logging.Logger;

@Provider
public class ApiExceptionHandler implements ExceptionMapper<Exception> {

    private static final int UNPROCESSABLE_ENTITY_STATUS = 422;

    private static final Response.StatusType UNPROCESSABLE_ENTITY = new Response.StatusType() {
        @Override
        public int getStatusCode() {
            return UNPROCESSABLE_ENTITY_STATUS;
        }

        @Override
        public Response.Status.Family getFamily() {
            return Response.Status.Family.CLIENT_ERROR;
        }

        @Override
        public String getReasonPhrase() {
            return "Unprocessable Entity";
        }
    };

    private static final Logger LOGGER = Logger.getLogger(ApiExceptionHandler.class.getName());

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(Exception exception) {
        if (exception instanceof NotAuthorizedException) {
            return error(Response.Status.UNAUTHORIZED, "NOT_AUTHENTICATED", "Un joueur authentifié est requis.");
        }
        if (exception instanceof HeroAccessDeniedException) {
            return error(Response.Status.FORBIDDEN, "FORBIDDEN", exception.getMessage());
        }
        if (exception instanceof EquipmentNotFoundException) {
            return error(Response.Status.NOT_FOUND, "EQUIPMENT_NOT_FOUND", exception.getMessage());
        }
        if (exception instanceof ItemNotInInventoryException) {
            return error(Response.Status.CONFLICT, "ITEM_NOT_IN_INVENTORY", exception.getMessage());
        }
        if (exception instanceof HeroOutOfCombatException) {
            return error(Response.Status.CONFLICT, "HERO_OUT_OF_COMBAT", exception.getMessage());
        }
        if (exception instanceof ItemNotUsableException) {
            return error(UNPROCESSABLE_ENTITY, "ITEM_NOT_USABLE", exception.getMessage());
        }
        if (exception instanceof EquipmentNotAllowedException) {
            return error(UNPROCESSABLE_ENTITY, "EQUIPMENT_NOT_ALLOWED", exception.getMessage());
        }
        if (exception instanceof AuthenticationRequiredException) {
            return error(Response.Status.UNAUTHORIZED, "NOT_AUTHENTICATED", exception.getMessage());
        }
        if (exception instanceof GameNotFoundException) {
            return error(Response.Status.NOT_FOUND, "GAME_NOT_FOUND", exception.getMessage());
        }
        if (exception instanceof GameAccessDeniedException) {
            return error(Response.Status.FORBIDDEN, "FORBIDDEN", exception.getMessage());
        }
        if (exception instanceof PlayerAlreadyInOpenLobbyException) {
            return error(Response.Status.CONFLICT, "ALREADY_IN_LOBBY", exception.getMessage());
        }
        if (exception instanceof LobbyNotFoundException) {
            return error(Response.Status.NOT_FOUND, "LOBBY_NOT_FOUND", exception.getMessage());
        }
        if (exception instanceof LobbyFullException) {
            return error(Response.Status.CONFLICT, "LOBBY_FULL", exception.getMessage());
        }
        if (exception instanceof PlayerAlreadyMemberException) {
            return error(Response.Status.CONFLICT, "ALREADY_MEMBER", exception.getMessage());
        }
        if (exception instanceof LobbyClosedException) {
            return error(Response.Status.CONFLICT, "LOBBY_CLOSED", exception.getMessage());
        }
        if (exception instanceof PlayerNotInLobbyException) {
            return error(Response.Status.NOT_FOUND, "PLAYER_NOT_IN_LOBBY", exception.getMessage());
        }
        if (exception instanceof ForbiddenActionException) {
            return error(Response.Status.FORBIDDEN, "FORBIDDEN", exception.getMessage());
        }
        if (exception instanceof UnknownHeroException) {
            return error(Response.Status.NOT_FOUND, "HERO_NOT_FOUND", exception.getMessage());
        }
        if (exception instanceof HeroInGameException) {
            return error(Response.Status.CONFLICT, "HERO_IN_GAME", exception.getMessage());
        }
        if (exception instanceof NotHostException) {
            return error(Response.Status.FORBIDDEN, "NOT_HOST", exception.getMessage());
        }
        if (exception instanceof NotEnoughPlayersException) {
            return error(Response.Status.CONFLICT, "NOT_ENOUGH_PLAYERS", exception.getMessage());
        }
        if (exception instanceof PlayersNotReadyException) {
            return error(Response.Status.CONFLICT, "PLAYERS_NOT_READY", exception.getMessage());
        }
        if (exception instanceof GameAlreadyStartedException) {
            return error(Response.Status.CONFLICT, "GAME_ALREADY_STARTED", exception.getMessage());
        }
        if (exception instanceof PseudonymAlreadyTakenException) {
            return error(Response.Status.CONFLICT, "PSEUDONYM_TAKEN", exception.getMessage());
        }
        if (exception instanceof EmailAlreadyTakenException) {
            return error(Response.Status.CONFLICT, "EMAIL_TAKEN", exception.getMessage());
        }
        if (exception instanceof ProfileAccessForbiddenException) {
            return error(Response.Status.FORBIDDEN, "FORBIDDEN", exception.getMessage());
        }
        if (exception instanceof PlayerNotFoundException) {
            return error(Response.Status.NOT_FOUND, "PLAYER_NOT_FOUND", exception.getMessage());
        }
        if (exception instanceof InvalidCredentialsException) {
            return error(Response.Status.UNAUTHORIZED, "INVALID_CREDENTIALS", exception.getMessage());
        }
        if (exception instanceof InvalidLoginInputException) {
            return error(Response.Status.BAD_REQUEST, "INVALID_REQUEST", exception.getMessage());
        }
        if (exception instanceof PasswordTooShortException) {
            return error(UNPROCESSABLE_ENTITY, "PASSWORD_TOO_SHORT", exception.getMessage());
        }
        if (exception instanceof InvalidPlayerDataException) {
            return error(Response.Status.BAD_REQUEST, "INVALID_REQUEST", exception.getMessage());
        }
        if (exception instanceof HeroAlreadyExistsException) {
            return error(Response.Status.CONFLICT, "HERO_ALREADY_EXISTS", exception.getMessage());
        }
        if (exception instanceof HeroNotFoundException || exception instanceof AttackHeroUseCase.HeroNotFoundException) {
            return error(Response.Status.NOT_FOUND, "HERO_NOT_FOUND", exception.getMessage());
        }
        if (exception instanceof AttackHeroUseCase.TargetNotFoundException) {
            return error(Response.Status.NOT_FOUND, "TARGET_NOT_FOUND", exception.getMessage());
        }
        if (exception instanceof InvalidAttackException attackException) {
            return attackError(attackException);
        }
        if (exception instanceof HeroInventoryFullException || exception instanceof InventoryFullException) {
            return error(Response.Status.CONFLICT, "INVENTORY_FULL", "L'inventaire du héros est plein.");
        }
        if (exception instanceof DomainException
                || exception instanceof InvalidHeroInputException
                || exception instanceof InvalidAttackRequestException
                || exception instanceof InvalidItemNameException
                || exception instanceof InvalidHeroIdException) {
            return error(Response.Status.BAD_REQUEST, "INVALID_REQUEST", exception.getMessage());
        }
        if (exception instanceof JsonProcessingException || exception instanceof BadRequestException) {
            return error(Response.Status.BAD_REQUEST, "INVALID_REQUEST", "Le corps JSON est invalide.");
        }
        if (exception instanceof WebApplicationException httpException) {
            Response response = httpException.getResponse();
            return Response.fromResponse(response)
                    .type(MediaType.APPLICATION_JSON_TYPE)
                    .entity(body(response.getStatus(), "HTTP_ERROR", response.getStatusInfo().getReasonPhrase()))
                    .build();
        }

        LOGGER.log(Level.SEVERE, "Erreur inattendue pendant le traitement de la requête.", exception);
        return error(Response.Status.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Une erreur interne est survenue.");
    }

    private Response attackError(InvalidAttackException exception) {
        String message = exception.getMessage();
        return switch (exception.getReason()) {
            case SAME_HERO -> error(UNPROCESSABLE_ENTITY, "INVALID_TARGET", message);
            case HERO_NOT_IN_GAME -> error(Response.Status.CONFLICT, "HERO_NOT_IN_GAME", message);
            case DIFFERENT_GAMES -> error(Response.Status.CONFLICT, "TARGET_NOT_IN_SAME_GAME", message);
            case AMBIGUOUS_GAME -> error(Response.Status.CONFLICT, "AMBIGUOUS_GAME", message);
            case ATTACKER_NOT_OWNED -> error(Response.Status.FORBIDDEN, "FORBIDDEN", message);
            case ATTACKER_ELIMINATED -> error(Response.Status.CONFLICT, "HERO_OUT_OF_COMBAT", message);
            case TARGET_ELIMINATED -> error(Response.Status.CONFLICT, "TARGET_OUT_OF_COMBAT", message);
            case UNKNOWN_WEAPON -> error(UNPROCESSABLE_ENTITY, "EQUIPMENT_NOT_ALLOWED", message);
        };
    }

    private Response error(Response.StatusType status, String code, String message) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(body(status.getStatusCode(), code, message))
                .build();
    }

    private ApiErrorResponse body(int status, String code, String message) {
        return new ApiErrorResponse(Instant.now(), status, code, message, uriInfo.getRequestUri().getRawPath());
    }
}

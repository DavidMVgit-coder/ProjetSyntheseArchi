package api.error;

import api.security.AuthenticationRequiredException;
import com.fasterxml.jackson.core.JsonProcessingException;
import game.api.InvalidAttackRequestException;
import game.application.attackHero.AttackHeroUseCase;
import game.application.getGame.GameAccessDeniedException;
import game.application.getGame.GameNotFoundException;
import game.domain.exception.InvalidAttackException;
import hero.application.HeroAccessDeniedException;
import hero.application.InvalidHeroInputException;
import hero.application.equipHero.EquipmentNotFoundException;
import hero.application.getHero.HeroNotFoundException;
import hero.application.getHero.InvalidHeroIdException;
import hero.application.useItem.HeroOutOfCombatException;
import hero.domain.exception.DomainException;
import hero.domain.exception.EquipmentNotAllowedException;
import hero.domain.exception.HeroAlreadyExistsException;
import hero.domain.exception.HeroInventoryFullException;
import hero.domain.exception.InvalidCharacteristicException;
import hero.domain.exception.InvalidHeroNameException;
import hero.domain.exception.ItemNotInInventoryException;
import hero.domain.exception.ItemNotUsableException;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotAuthorizedException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import lobby.api.InvalidLobbyRequestException;
import lobby.application.ForbiddenActionException;
import lobby.application.LobbyNotFoundException;
import lobby.application.selectHero.HeroInGameException;
import lobby.application.selectHero.UnknownHeroException;
import lobby.domain.exception.AlreadyMemberException;
import lobby.domain.exception.GameAlreadyStartedException;
import lobby.domain.exception.LobbyFullException;
import lobby.domain.exception.NotEnoughPlayersException;
import lobby.domain.exception.NotHostException;
import lobby.domain.exception.PlayerAlreadyInOpenLobbyException;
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

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@Provider
public class ApiExceptionHandler implements ExceptionMapper<Exception> {

    private static final Logger LOGGER = Logger.getLogger(ApiExceptionHandler.class.getName());

    private record ErrorMapping(int status, String code, String fixedDescription) {
    }

    private static final Map<Class<? extends Exception>, ErrorMapping> ERRORS = new LinkedHashMap<>();

    static {
        on(NotAuthorizedException.class, 401, "NOT_AUTHENTICATED", "Un joueur authentifié est requis.");
        on(AuthenticationRequiredException.class, 401, "NOT_AUTHENTICATED");
        on(InvalidCredentialsException.class, 401, "INVALID_CREDENTIALS");

        on(HeroAccessDeniedException.class, 403, "FORBIDDEN");
        on(GameAccessDeniedException.class, 403, "FORBIDDEN");
        on(ForbiddenActionException.class, 403, "FORBIDDEN");
        on(ProfileAccessForbiddenException.class, 403, "FORBIDDEN");
        on(NotHostException.class, 403, "NOT_HOST");

        on(EquipmentNotFoundException.class, 404, "EQUIPMENT_NOT_FOUND");
        on(GameNotFoundException.class, 404, "GAME_NOT_FOUND");
        on(LobbyNotFoundException.class, 404, "LOBBY_NOT_FOUND");
        on(PlayerNotInLobbyException.class, 404, "PLAYER_NOT_IN_LOBBY");
        on(PlayerNotFoundException.class, 404, "PLAYER_NOT_FOUND");
        on(UnknownHeroException.class, 404, "HERO_NOT_FOUND");
        on(HeroNotFoundException.class, 404, "HERO_NOT_FOUND");
        on(AttackHeroUseCase.HeroNotFoundException.class, 404, "HERO_NOT_FOUND");
        on(AttackHeroUseCase.TargetNotFoundException.class, 404, "TARGET_NOT_FOUND");

        on(ItemNotInInventoryException.class, 409, "ITEM_NOT_IN_INVENTORY");
        on(HeroOutOfCombatException.class, 409, "HERO_OUT_OF_COMBAT");
        on(PlayerAlreadyInOpenLobbyException.class, 409, "ALREADY_IN_LOBBY");
        on(LobbyFullException.class, 409, "LOBBY_FULL");
        on(AlreadyMemberException.class, 409, "ALREADY_MEMBER");
        on(HeroInGameException.class, 409, "HERO_IN_GAME");
        on(NotEnoughPlayersException.class, 409, "NOT_ENOUGH_PLAYERS");
        on(PlayersNotReadyException.class, 409, "PLAYERS_NOT_READY");
        on(GameAlreadyStartedException.class, 409, "GAME_ALREADY_STARTED");
        on(PseudonymAlreadyTakenException.class, 409, "PSEUDONYM_TAKEN");
        on(EmailAlreadyTakenException.class, 409, "EMAIL_TAKEN");
        on(HeroAlreadyExistsException.class, 409, "HERO_NAME_TAKEN");
        on(HeroInventoryFullException.class, 409, "INVENTORY_FULL", "L'inventaire du héros est plein.");

        on(ItemNotUsableException.class, 422, "ITEM_NOT_USABLE");
        on(EquipmentNotAllowedException.class, 422, "EQUIPMENT_NOT_ALLOWED");
        on(PasswordTooShortException.class, 422, "PASSWORD_TOO_SHORT");
        on(InvalidHeroNameException.class, 422, "INVALID_HERO_NAME");
        on(InvalidCharacteristicException.class, 422, "INVALID_ABILITY_SCORE");

        on(DomainException.class, 400, "INVALID_REQUEST");
        on(InvalidHeroInputException.class, 400, "INVALID_REQUEST");
        on(InvalidAttackRequestException.class, 400, "INVALID_REQUEST");
        on(InvalidLobbyRequestException.class, 400, "INVALID_REQUEST");
        on(InvalidHeroIdException.class, 400, "INVALID_REQUEST");
        on(InvalidLoginInputException.class, 400, "INVALID_REQUEST");
        on(InvalidPlayerDataException.class, 400, "INVALID_REQUEST");
        on(JsonProcessingException.class, 400, "INVALID_REQUEST", "Le corps JSON est invalide.");
        on(BadRequestException.class, 400, "INVALID_REQUEST", "Le corps JSON est invalide.");
    }

    private static void on(Class<? extends Exception> type, int status, String code) {
        on(type, status, code, null);
    }

    private static void on(Class<? extends Exception> type, int status, String code, String fixedDescription) {
        ERRORS.put(type, new ErrorMapping(status, code, fixedDescription));
    }

    @Override
    public Response toResponse(Exception exception) {
        if (exception instanceof InvalidAttackException attackException) {
            return attackError(attackException);
        }
        for (Map.Entry<Class<? extends Exception>, ErrorMapping> entry : ERRORS.entrySet()) {
            if (entry.getKey().isInstance(exception)) {
                ErrorMapping mapping = entry.getValue();
                String description = mapping.fixedDescription() != null
                        ? mapping.fixedDescription()
                        : exception.getMessage();
                return error(mapping.status(), mapping.code(), description);
            }
        }
        if (exception instanceof WebApplicationException httpException) {
            Response response = httpException.getResponse();
            return Response.fromResponse(response)
                    .type(MediaType.APPLICATION_JSON_TYPE)
                    .entity(new ApiErrorResponse("HTTP_ERROR", response.getStatusInfo().getReasonPhrase()))
                    .build();
        }

        LOGGER.log(Level.SEVERE, "Erreur inattendue pendant le traitement de la requête.", exception);
        return error(500, "INTERNAL_ERROR", "Une erreur interne est survenue.");
    }

    private Response attackError(InvalidAttackException exception) {
        String message = exception.getMessage();
        return switch (exception.getReason()) {
            case SAME_HERO -> error(422, "INVALID_TARGET", message);
            case HERO_NOT_IN_GAME -> error(409, "HERO_NOT_IN_GAME", message);
            case DIFFERENT_GAMES -> error(409, "TARGET_NOT_IN_SAME_GAME", message);
            case AMBIGUOUS_GAME -> error(409, "AMBIGUOUS_GAME", message);
            case ATTACKER_NOT_OWNED -> error(403, "FORBIDDEN", message);
            case ATTACKER_ELIMINATED -> error(409, "HERO_OUT_OF_COMBAT", message);
            case TARGET_ELIMINATED -> error(409, "TARGET_OUT_OF_COMBAT", message);
            case UNKNOWN_WEAPON -> error(422, "EQUIPMENT_NOT_ALLOWED", message);
        };
    }

    private Response error(int status, String code, String description) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(new ApiErrorResponse(code, description))
                .build();
    }
}

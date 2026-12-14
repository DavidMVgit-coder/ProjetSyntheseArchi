package lobby.application.selectHero;

import lobby.application.ForbiddenActionException;
import lobby.application.LobbyNotFoundException;
import lobby.application.LobbyOutput;
import lobby.application.LobbyOutputMapper;
import lobby.application.port.ActiveGames;
import lobby.application.port.HeroCatalog;
import lobby.application.port.HeroSummary;
import lobby.application.port.LobbyRepository;
import lobby.domain.Lobby;
import lobby.domain.LobbyStatus;

import java.util.Objects;
import java.util.UUID;

public class SelectHeroUseCase {

    private final LobbyRepository lobbyRepository;
    private final HeroCatalog heroCatalog;
    private final ActiveGames activeGames;
    private final LobbyOutputMapper outputMapper;

    public SelectHeroUseCase(LobbyRepository lobbyRepository,
                             HeroCatalog heroCatalog,
                             ActiveGames activeGames,
                             LobbyOutputMapper outputMapper) {
        this.lobbyRepository = Objects.requireNonNull(lobbyRepository);
        this.heroCatalog = Objects.requireNonNull(heroCatalog);
        this.activeGames = Objects.requireNonNull(activeGames);
        this.outputMapper = Objects.requireNonNull(outputMapper);
    }

    public LobbyOutput execute(UUID lobbyId, UUID playerId, UUID heroId, UUID authenticatedPlayerId) {
        Objects.requireNonNull(lobbyId, "L'identifiant du lobby est obligatoire.");
        Objects.requireNonNull(playerId, "L'identifiant du joueur est obligatoire.");
        Objects.requireNonNull(heroId, "L'identifiant du héros est obligatoire.");
        Objects.requireNonNull(authenticatedPlayerId, "Le joueur authentifié est obligatoire.");

        synchronized (lobbyRepository) {
            Lobby lobby = lobbyRepository.findById(lobbyId)
                    .filter(candidate -> candidate.getStatus() != LobbyStatus.CLOSED)
                    .map(Lobby::copy)
                    .orElseThrow(() -> new LobbyNotFoundException(lobbyId));

            if (!playerId.equals(authenticatedPlayerId)) {
                throw new ForbiddenActionException("Un joueur ne peut sélectionner un héros que pour lui-même.");
            }
            lobby.checkCanSelectHero(playerId);

            HeroSummary hero = heroCatalog.findById(heroId)
                    .orElseThrow(() -> new UnknownHeroException(heroId));

            if (!authenticatedPlayerId.equals(hero.ownerId())) {
                throw new ForbiddenActionException("Un joueur ne peut sélectionner que ses propres héros.");
            }

            if (activeGames.isHeroInActiveGame(heroId)) {
                throw new HeroInGameException(heroId);
            }

            lobby.selectHero(playerId, heroId);
            lobbyRepository.save(lobby);

            return outputMapper.toOutput(lobby);
        }
    }
}

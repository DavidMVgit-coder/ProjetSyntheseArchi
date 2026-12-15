package lobby.application.selectHero;

import lobby.application.ForbiddenActionException;
import lobby.application.LobbyNotFoundException;
import lobby.application.LobbyOutput;
import lobby.application.LobbyOutputMapper;
import lobby.application.port.HeroSummary;
import lobby.domain.Lobby;
import lobby.domain.exception.GameAlreadyStartedException;
import lobby.domain.exception.PlayerNotInLobbyException;
import lobby.infrastructure.InMemoryActiveGames;
import lobby.infrastructure.InMemoryHeroCatalog;
import lobby.infrastructure.InMemoryLobbyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SelectHeroUseCaseTest {

    private final UUID aria = UUID.randomUUID();
    private final UUID bram = UUID.randomUUID();
    private final UUID thorinId = UUID.randomUUID();
    private final UUID secondAriaHeroId = UUID.randomUUID();
    private final UUID eldrinId = UUID.randomUUID();

    private InMemoryLobbyRepository lobbyRepository;
    private InMemoryHeroCatalog heroCatalog;
    private InMemoryActiveGames activeGames;
    private SelectHeroUseCase useCase;
    private Lobby lobby;

    @BeforeEach
    void setUp() {
        lobbyRepository = new InMemoryLobbyRepository();
        heroCatalog = new InMemoryHeroCatalog();
        activeGames = new InMemoryActiveGames();
        LobbyOutputMapper outputMapper = new LobbyOutputMapper(playerId -> Optional.of("Joueur"), heroCatalog);
        useCase = new SelectHeroUseCase(lobbyRepository, heroCatalog, activeGames, outputMapper);

        heroCatalog.add(new HeroSummary(thorinId, "Thorin", aria));
        heroCatalog.add(new HeroSummary(secondAriaHeroId, "Lyra", aria));
        heroCatalog.add(new HeroSummary(eldrinId, "Eldrin", bram));

        lobby = new Lobby(aria);
        lobby.join(bram);
        lobbyRepository.create(lobby);
    }

    @Test
    void aMemberSelectsOneOfTheirHeroes() {
        LobbyOutput output = useCase.execute(lobby.getId(), aria, thorinId, aria);

        assertEquals(Optional.of(thorinId), lobbyRepository.findById(lobby.getId()).orElseThrow().getSelectedHeroId(aria));
        assertEquals(thorinId, output.players().get(0).hero().id());
        assertEquals("Thorin", output.players().get(0).hero().name());
        assertNull(output.players().get(1).hero());
    }

    @Test
    void aNewSelectionReplacesThePreviousOne() {
        useCase.execute(lobby.getId(), aria, thorinId, aria);
        LobbyOutput output = useCase.execute(lobby.getId(), aria, secondAriaHeroId, aria);

        assertEquals(secondAriaHeroId, output.players().get(0).hero().id());
        assertEquals("Lyra", output.players().get(0).hero().name());
    }

    @Test
    void aPlayerCannotSelectForAnotherPlayer() {
        assertThrows(ForbiddenActionException.class,
                () -> useCase.execute(lobby.getId(), bram, eldrinId, aria));
    }

    @Test
    void aPlayerCannotSelectTheHeroOfAnotherPlayer() {
        assertThrows(ForbiddenActionException.class,
                () -> useCase.execute(lobby.getId(), aria, eldrinId, aria));
    }

    @Test
    void anUnknownHeroIsRefused() {
        assertThrows(UnknownHeroException.class,
                () -> useCase.execute(lobby.getId(), aria, UUID.randomUUID(), aria));
    }

    @Test
    void aHeroAlreadyInAGameIsRefused() {
        activeGames.add(thorinId);

        assertThrows(HeroInGameException.class,
                () -> useCase.execute(lobby.getId(), aria, thorinId, aria));
    }

    @Test
    void anUnknownOrClosedLobbyIsRefused() {
        assertThrows(LobbyNotFoundException.class,
                () -> useCase.execute(UUID.randomUUID(), aria, thorinId, aria));

        lobby.leave(bram);
        lobby.leave(aria);
        lobbyRepository.save(lobby);

        assertThrows(LobbyNotFoundException.class,
                () -> useCase.execute(lobby.getId(), aria, thorinId, aria));
    }

    @Test
    void aPlayerWhoIsNotAMemberIsRefused() {
        UUID carla = UUID.randomUUID();
        UUID carlaHero = UUID.randomUUID();
        heroCatalog.add(new HeroSummary(carlaHero, "Carla", carla));

        assertThrows(PlayerNotInLobbyException.class,
                () -> useCase.execute(lobby.getId(), carla, carlaHero, carla));
    }

    @Test
    void cannotChangeHeroOnceGameHasStarted() {
        lobby.selectHero(aria, thorinId);
        lobby.selectHero(bram, eldrinId);
        lobby.startGame(aria);
        lobbyRepository.save(lobby);

        assertThrows(GameAlreadyStartedException.class,
                () -> useCase.execute(lobby.getId(), aria, secondAriaHeroId, aria));
    }

    @Test
    void reselectingAHeroAfterTheLaunchSaysTheGameHasStarted() {
        lobby.selectHero(aria, thorinId);
        lobby.selectHero(bram, eldrinId);
        lobby.startGame(aria);
        lobbyRepository.save(lobby);
        activeGames.add(thorinId);

        assertThrows(GameAlreadyStartedException.class,
                () -> useCase.execute(lobby.getId(), aria, thorinId, aria));
    }

    @Test
    void aPlayerOutsideTheLobbyIsNotAMemberEvenWithTheHeroOfAnotherPlayer() {
        UUID carla = UUID.randomUUID();

        assertThrows(PlayerNotInLobbyException.class,
                () -> useCase.execute(lobby.getId(), carla, thorinId, carla));
    }

    @Test
    void aHeroWithoutOwnerCannotBeSelected() {
        UUID orphanHero = UUID.randomUUID();
        heroCatalog.add(new HeroSummary(orphanHero, "Orphelin", null));

        assertThrows(ForbiddenActionException.class,
                () -> useCase.execute(lobby.getId(), aria, orphanHero, aria));
    }
}

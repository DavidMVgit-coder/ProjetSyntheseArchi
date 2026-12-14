package lobby.application.startGame;

import lobby.application.LobbyNotFoundException;
import lobby.application.port.GameLauncher;
import lobby.application.port.StartedGame;
import lobby.domain.Lobby;
import lobby.domain.LobbyStatus;
import lobby.domain.Seat;
import lobby.domain.exception.GameAlreadyStartedException;
import lobby.domain.exception.NotEnoughPlayersException;
import lobby.domain.exception.NotHostException;
import lobby.domain.exception.PlayersNotReadyException;
import lobby.infrastructure.InMemoryLobbyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StartGameUseCaseTest {

    private static final int WAIT_TIMEOUT_SECONDS = 5;

    private final UUID host = UUID.randomUUID();
    private final UUID guest = UUID.randomUUID();
    private final UUID hostHero = UUID.randomUUID();
    private final UUID guestHero = UUID.randomUUID();

    private final InMemoryLobbyRepository repository = new InMemoryLobbyRepository();
    private final RecordingLauncher launcher = new RecordingLauncher();
    private final StartGameUseCase useCase = new StartGameUseCase(repository, launcher);

    @Test
    void theHostStartsTheGameWithTheSelectedHeroes() {
        Lobby lobby = readyLobby();

        StartedGame game = useCase.execute(lobby.getId(), host);

        assertSame(launcher.lastGame, game);
        assertEquals(List.of(List.of(new Seat(host, hostHero), new Seat(guest, guestHero))), launcher.launchedSeats);
        assertEquals(LobbyStatus.STARTED, repository.findById(lobby.getId()).orElseThrow().getStatus());
    }

    @Test
    void anUnknownLobbyIsReported() {
        assertThrows(LobbyNotFoundException.class, () -> useCase.execute(UUID.randomUUID(), host));
        assertTrue(launcher.launchedSeats.isEmpty());
    }

    @Test
    void theRulesOfTheLobbyAreAppliedBeforeAnyGameIsCreated() {
        Lobby ready = readyLobby();
        assertThrows(NotHostException.class, () -> useCase.execute(ready.getId(), guest));

        Lobby alone = new Lobby(UUID.randomUUID());
        repository.create(alone);
        assertThrows(NotEnoughPlayersException.class, () -> useCase.execute(alone.getId(), alone.getHostId()));

        Lobby notReady = new Lobby(UUID.randomUUID());
        notReady.join(UUID.randomUUID());
        repository.create(notReady);
        assertThrows(PlayersNotReadyException.class, () -> useCase.execute(notReady.getId(), notReady.getHostId()));

        assertTrue(launcher.launchedSeats.isEmpty());
        assertEquals(LobbyStatus.OPEN, ready.getStatus());
    }

    @Test
    void aStartedGameCannotBeStartedAgain() {
        Lobby lobby = readyLobby();
        useCase.execute(lobby.getId(), host);

        assertThrows(GameAlreadyStartedException.class, () -> useCase.execute(lobby.getId(), host));
        assertEquals(1, launcher.launchedSeats.size());
    }

    @Test
    void theLobbyStaysOpenIfTheGameCannotBeCreated() {
        Lobby lobby = readyLobby();
        launcher.failure = new IllegalStateException("Héros introuvable");

        assertThrows(IllegalStateException.class, () -> useCase.execute(lobby.getId(), host));

        assertEquals(LobbyStatus.OPEN, lobby.getStatus());
    }

    @Test
    void rejectsAMissingPlayerBeforeUsingTheRepository() {
        assertThrows(NullPointerException.class, () -> useCase.execute(UUID.randomUUID(), null));
    }

    @Test
    @Timeout(15)
    void onlyOneOfTwoSimultaneousStartsCreatesAGame() throws Exception {
        Lobby lobby = readyLobby();
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        List<Future<?>> results = new ArrayList<>();

        try {
            for (int i = 0; i < 2; i++) {
                results.add(executor.submit(() -> {
                    start.await(WAIT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                    return useCase.execute(lobby.getId(), host);
                }));
            }

            int successes = 0;
            for (Future<?> result : results) {
                try {
                    result.get(WAIT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                    successes++;
                } catch (ExecutionException exception) {
                    assertInstanceOf(GameAlreadyStartedException.class, exception.getCause());
                }
            }
            assertEquals(1, successes);
            assertEquals(1, launcher.launchedSeats.size());
        } finally {
            executor.shutdownNow();
        }
    }

    private Lobby readyLobby() {
        Lobby lobby = new Lobby(host);
        lobby.join(guest);
        lobby.selectHero(host, hostHero);
        lobby.selectHero(guest, guestHero);
        repository.create(lobby);
        return lobby;
    }

    private static final class RecordingLauncher implements GameLauncher {

        private final List<List<Seat>> launchedSeats = new ArrayList<>();
        private StartedGame lastGame;
        private RuntimeException failure;

        @Override
        public synchronized StartedGame launch(UUID lobbyId, List<Seat> seats) {
            if (failure != null) {
                throw failure;
            }
            launchedSeats.add(seats);
            lastGame = new StartedGame("g-" + launchedSeats.size(), lobbyId, "FREE_FOR_ALL", "IN_PROGRESS", null, List.of());
            return lastGame;
        }
    }
}

package lobby.application.joinLobby;

import lobby.application.LobbyNotFoundException;
import lobby.application.LobbyOutput;
import lobby.application.LobbyOutputMapper;
import lobby.application.createLobby.CreateLobbyUseCase;
import lobby.application.port.HeroSummary;
import lobby.application.port.LobbyRepository;
import lobby.application.selectHero.SelectHeroUseCase;
import lobby.domain.Lobby;
import lobby.domain.exception.AlreadyMemberException;
import lobby.domain.exception.GameAlreadyStartedException;
import lobby.domain.exception.LobbyFullException;
import lobby.domain.exception.PlayerAlreadyInOpenLobbyException;
import lobby.infrastructure.InMemoryActiveGames;
import lobby.infrastructure.InMemoryHeroCatalog;
import lobby.infrastructure.InMemoryLobbyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JoinLobbyUseCaseTest {

    private final UUID host = UUID.randomUUID();
    private final UUID guest = UUID.randomUUID();
    private final Lobby lobby = new Lobby(host);
    private final LobbyRepository repository = new InMemoryLobbyRepository();
    private final InMemoryHeroCatalog heroes = new InMemoryHeroCatalog();
    private final LobbyOutputMapper mapper = new LobbyOutputMapper(
            playerId -> Optional.of("pseudo-" + playerId), heroes);
    private final JoinLobbyUseCase useCase = new JoinLobbyUseCase(repository, mapper);

    @BeforeEach
    void setUp() {
        repository.create(lobby);
    }

    @Test
    void storesTheNewMemberAndReturnsTheUpdatedLobbyWithExistingHeroSelections() {
        UUID heroId = UUID.randomUUID();
        heroes.add(new HeroSummary(heroId, "Thorin", Optional.of(host)));
        lobby.selectHero(host, heroId);

        LobbyOutput output = useCase.execute(lobby.getId(), guest);

        assertEquals(lobby.getId(), output.id());
        assertEquals(host, output.hostId());
        assertEquals("OPEN", output.state());
        assertEquals(2, output.availableSeats());
        assertEquals(List.of(
                new LobbyOutput.Member(host, "pseudo-" + host, new LobbyOutput.SelectedHero(heroId, "Thorin")),
                new LobbyOutput.Member(guest, "pseudo-" + guest, null)), output.players());
        assertEquals(List.of(host, guest), repository.findById(lobby.getId()).orElseThrow().getMemberIds());
    }

    @Test
    void rejectsAnUnknownLobby() {
        assertThrows(LobbyNotFoundException.class, () -> useCase.execute(UUID.randomUUID(), guest));
    }

    @Test
    void reportsAnExistingMemberOfThisLobbySeparatelyFromMembershipInAnotherLobby() {
        useCase.execute(lobby.getId(), guest);

        assertThrows(AlreadyMemberException.class, () -> useCase.execute(lobby.getId(), guest));
        assertEquals(List.of(host, guest), storedLobby().getMemberIds());
    }

    @Test
    void checksExistingMembershipThenCapacityBeforeLookingAtOtherLobbies() {
        lobby.join(UUID.randomUUID());
        lobby.join(UUID.randomUUID());
        lobby.join(UUID.randomUUID());
        repository.create(new Lobby(guest));

        assertThrows(AlreadyMemberException.class, () -> useCase.execute(lobby.getId(), host));
        assertThrows(LobbyFullException.class, () -> useCase.execute(lobby.getId(), guest));
        assertEquals(4, storedLobby().getMemberIds().size());
    }

    @Test
    void rejectsAMemberOfAnotherOpenLobbyUntilTheyLeaveIt() {
        Lobby other = new Lobby(UUID.randomUUID());
        other.join(guest);
        repository.create(other);

        assertThrows(PlayerAlreadyInOpenLobbyException.class, () -> useCase.execute(lobby.getId(), guest));
        assertEquals(List.of(host), storedLobby().getMemberIds());

        other.leave(guest);
        repository.save(other);
        useCase.execute(lobby.getId(), guest);
        assertEquals(List.of(host, guest), storedLobby().getMemberIds());
    }

    @Test
    void aClosedLobbyIsNotFoundEvenIfThePlayerIsInAnotherLobby() {
        lobby.leave(host);
        repository.create(new Lobby(guest));

        assertThrows(LobbyNotFoundException.class, () -> useCase.execute(lobby.getId(), guest));
        assertEquals(List.of(), storedLobby().getMemberIds());
    }

    @Test
    void rejectsALobbyWhoseGameHasStarted() {
        UUID member = UUID.randomUUID();
        lobby.join(member);
        lobby.selectHero(host, UUID.randomUUID());
        lobby.selectHero(member, UUID.randomUUID());
        lobby.startGame(host);
        repository.create(new Lobby(guest));

        assertThrows(GameAlreadyStartedException.class, () -> useCase.execute(lobby.getId(), guest));
        assertEquals(List.of(host, member), storedLobby().getMemberIds());
    }

    @Test
    @Timeout(15)
    void onlyOnePlayerCanTakeTheLastSeat() throws Exception {
        lobby.join(UUID.randomUUID());
        lobby.join(UUID.randomUUID());
        UUID otherGuest = UUID.randomUUID();

        assertOnlyOneSucceeds(
                () -> useCase.execute(lobby.getId(), guest),
                () -> useCase.execute(lobby.getId(), otherGuest),
                LobbyFullException.class);

        assertEquals(4, storedLobby().getMemberIds().size());
        assertEquals(0, storedLobby().getAvailableSlots());
    }

    @Test
    @Timeout(15)
    void aPlayerCannotJoinTwoLobbiesAtOnce() throws Exception {
        Lobby other = new Lobby(UUID.randomUUID());
        repository.create(other);

        assertOnlyOneSucceeds(
                () -> useCase.execute(lobby.getId(), guest),
                () -> useCase.execute(other.getId(), guest),
                PlayerAlreadyInOpenLobbyException.class);

        assertEquals(1, countLobbiesWithGuest());
    }

    @Test
    @Timeout(15)
    void aPlayerCannotCreateAndJoinDifferentLobbiesAtOnce() throws Exception {
        CreateLobbyUseCase create = new CreateLobbyUseCase(repository, mapper);

        assertOnlyOneSucceeds(
                () -> useCase.execute(lobby.getId(), guest),
                () -> create.execute(guest),
                PlayerAlreadyInOpenLobbyException.class);

        assertEquals(1, countLobbiesWithGuest());
    }

    @Test
    @Timeout(15)
    void joiningAndSelectingAHeroAtTheSameTimePreservesBothChanges() throws Exception {
        UUID heroId = UUID.randomUUID();
        heroes.add(new HeroSummary(heroId, "Thorin", Optional.of(host)));
        SelectHeroUseCase select = new SelectHeroUseCase(repository, heroes, new InMemoryActiveGames(), mapper);
        CyclicBarrier start = new CyclicBarrier(2);

        try (var executor = Executors.newFixedThreadPool(2)) {
            var joining = executor.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return useCase.execute(lobby.getId(), guest);
            });
            var selecting = executor.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return select.execute(lobby.getId(), host, heroId, host);
            });
            joining.get(5, TimeUnit.SECONDS);
            selecting.get(5, TimeUnit.SECONDS);
        }

        assertEquals(List.of(host, guest), storedLobby().getMemberIds());
        assertEquals(Optional.of(heroId), storedLobby().getSelectedHeroId(host));
    }

    private Lobby storedLobby() {
        return repository.findById(lobby.getId()).orElseThrow();
    }

    private long countLobbiesWithGuest() {
        return repository.findAll().stream().filter(candidate -> candidate.getMemberIds().contains(guest)).count();
    }

    private void assertOnlyOneSucceeds(Runnable first, Runnable second,
                                       Class<? extends RuntimeException> expectedFailure) throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var results = List.of(first, second).stream().map(action -> executor.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                action.run();
                return null;
            })).toList();

            int successes = 0;
            for (var result : results) {
                try {
                    result.get(5, TimeUnit.SECONDS);
                    successes++;
                } catch (ExecutionException exception) {
                    assertInstanceOf(expectedFailure, exception.getCause());
                }
            }
            assertEquals(1, successes);
        }
    }
}

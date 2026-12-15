package lobby.domain;

import lobby.domain.exception.AlreadyMemberException;
import lobby.domain.exception.GameAlreadyStartedException;
import lobby.domain.exception.LobbyFullException;
import lobby.domain.exception.PlayerNotInLobbyException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LobbyTest {

    private static final int EXPECTED_LOBBY_CAPACITY = 4;
    private static final int EXPECTED_INITIAL_AVAILABLE_SLOTS = 3;

    @Test
    void creatorBecomesHostAndFirstMember() {
        UUID creatorId = UUID.randomUUID();

        Lobby lobby = new Lobby(creatorId);

        assertEquals(creatorId, lobby.getHostId());
        assertEquals(List.of(creatorId), lobby.getMemberIds());
    }

    @Test
    void startsOpenWithCapacityForFourPlayersAndThreeAvailableSlots() {
        Lobby lobby = new Lobby(UUID.randomUUID());

        assertEquals(LobbyStatus.OPEN, lobby.getStatus());
        assertEquals(EXPECTED_LOBBY_CAPACITY, lobby.getCapacity());
        assertEquals(EXPECTED_INITIAL_AVAILABLE_SLOTS, lobby.getAvailableSlots());
    }

    @Test
    void assignsAnIdentifierToEachLobby() {
        Lobby firstLobby = new Lobby(UUID.randomUUID());
        Lobby secondLobby = new Lobby(UUID.randomUUID());

        assertNotNull(firstLobby.getId());
        assertNotNull(secondLobby.getId());
        assertNotEquals(firstLobby.getId(), secondLobby.getId());
    }

    @Test
    void membersCannotBeChangedThroughTheReturnedList() {
        UUID creatorId = UUID.randomUUID();
        Lobby lobby = new Lobby(creatorId);

        assertThrows(UnsupportedOperationException.class,
                () -> lobby.getMemberIds().add(UUID.randomUUID()));
        assertThrows(UnsupportedOperationException.class,
                () -> lobby.getMemberIds().remove(creatorId));

        assertEquals(List.of(creatorId), lobby.getMemberIds());
        assertEquals(EXPECTED_INITIAL_AVAILABLE_SLOTS, lobby.getAvailableSlots());
    }

    @Test
    void rejectsAMissingHost() {
        assertThrows(NullPointerException.class, () -> new Lobby(null));
    }

    @Test
    void joiningAddsThePlayerAfterTheHostWithoutSelectingAHero() {
        UUID host = UUID.randomUUID();
        UUID guest = UUID.randomUUID();
        Lobby lobby = new Lobby(host);

        lobby.join(guest);

        assertEquals(host, lobby.getHostId());
        assertEquals(List.of(host, guest), lobby.getMemberIds());
        assertEquals(2, lobby.getAvailableSlots());
        assertEquals(Optional.empty(), lobby.getSelectedHeroId(guest));
    }

    @Test
    void neitherTheHostNorAGuestCanJoinTwice() {
        UUID host = UUID.randomUUID();
        UUID guest = UUID.randomUUID();
        Lobby lobby = new Lobby(host);
        lobby.join(guest);

        assertThrows(AlreadyMemberException.class, () -> lobby.join(host));
        assertThrows(AlreadyMemberException.class, () -> lobby.join(guest));
        assertEquals(List.of(host, guest), lobby.getMemberIds());
    }

    @Test
    void aFullLobbyRejectsAFifthPlayerAndRecognizesExistingMembers() {
        UUID host = UUID.randomUUID();
        Lobby lobby = new Lobby(host);
        for (int i = 1; i < EXPECTED_LOBBY_CAPACITY; i++) {
            lobby.join(UUID.randomUUID());
        }
        List<UUID> members = lobby.getMemberIds();

        assertThrows(LobbyFullException.class, () -> lobby.join(UUID.randomUUID()));
        assertThrows(AlreadyMemberException.class, () -> lobby.join(host));
        assertEquals(members, lobby.getMemberIds());
        assertEquals(0, lobby.getAvailableSlots());
    }

    @Test
    void aStartedGameTakesPriorityOverAnExistingMembership() {
        UUID host = UUID.randomUUID();
        UUID guest = UUID.randomUUID();
        Lobby lobby = new Lobby(host);
        lobby.join(guest);
        lobby.selectHero(host, UUID.randomUUID());
        lobby.selectHero(guest, UUID.randomUUID());
        lobby.startGame(host);

        assertThrows(GameAlreadyStartedException.class, () -> lobby.join(host));
        assertEquals(List.of(host, guest), lobby.getMemberIds());
    }

    @Test
    void joiningCannotReopenAClosedLobby() {
        UUID host = UUID.randomUUID();
        Lobby lobby = new Lobby(host);
        lobby.leave(host);

        assertThrows(NoSuchElementException.class, () -> lobby.join(UUID.randomUUID()));
        assertEquals(LobbyStatus.CLOSED, lobby.getStatus());
        assertTrue(lobby.getMemberIds().isEmpty());
    }

    @Test
    void aMemberWhoLeavesFreesTheirSeat() {
        UUID host = UUID.randomUUID();
        UUID bram = UUID.randomUUID();
        Lobby lobby = new Lobby(host);
        lobby.join(bram);

        lobby.leave(bram);

        assertEquals(List.of(host), lobby.getMemberIds());
        assertEquals(EXPECTED_INITIAL_AVAILABLE_SLOTS, lobby.getAvailableSlots());
        assertEquals(LobbyStatus.OPEN, lobby.getStatus());
    }

    @Test
    void whenTheHostLeavesTheEarliestArrivedPlayerBecomesHost() {
        UUID host = UUID.randomUUID();
        UUID secondArrived = UUID.randomUUID();
        UUID thirdArrived = UUID.randomUUID();
        Lobby lobby = new Lobby(host);
        lobby.join(secondArrived);
        lobby.join(thirdArrived);

        lobby.leave(host);

        assertEquals(secondArrived, lobby.getHostId());
        assertEquals(List.of(secondArrived, thirdArrived), lobby.getMemberIds());
    }

    @Test
    void whenANonHostLeavesTheHostStaysTheSame() {
        UUID host = UUID.randomUUID();
        UUID bram = UUID.randomUUID();
        Lobby lobby = new Lobby(host);
        lobby.join(bram);

        lobby.leave(bram);

        assertEquals(host, lobby.getHostId());
    }

    @Test
    void whenTheLastPlayerLeavesTheLobbyIsClosed() {
        UUID host = UUID.randomUUID();
        Lobby lobby = new Lobby(host);

        lobby.leave(host);

        assertEquals(LobbyStatus.CLOSED, lobby.getStatus());
        assertTrue(lobby.getMemberIds().isEmpty());
    }

    @Test
    void aPlayerWhoIsNotAMemberCannotLeave() {
        Lobby lobby = new Lobby(UUID.randomUUID());

        assertThrows(PlayerNotInLobbyException.class, () -> lobby.leave(UUID.randomUUID()));
    }

    @Test
    void aPlayerCannotLeaveTwice() {
        UUID host = UUID.randomUUID();
        UUID bram = UUID.randomUUID();
        Lobby lobby = new Lobby(host);
        lobby.join(bram);
        lobby.leave(bram);

        assertThrows(PlayerNotInLobbyException.class, () -> lobby.leave(bram));
        assertFalse(lobby.getMemberIds().contains(bram));
    }

    @Test
    void isJoinableOnlyWhileOpenWithAnAvailableSlot() {
        UUID hostId = UUID.randomUUID();
        Lobby lobby = new Lobby(hostId);
        assertTrue(lobby.isJoinable());

        for (int i = 1; i < EXPECTED_LOBBY_CAPACITY; i++) {
            lobby.join(UUID.randomUUID());
        }
        assertFalse(lobby.isJoinable());

        Lobby closed = new Lobby(hostId);
        closed.leave(hostId);
        assertFalse(closed.isJoinable());
    }

    @Test
    void aMemberCanSelectAHero() {
        UUID host = UUID.randomUUID();
        UUID heroId = UUID.randomUUID();
        Lobby lobby = new Lobby(host);

        lobby.selectHero(host, heroId);

        assertEquals(Optional.of(heroId), lobby.getSelectedHeroId(host));
    }

    @Test
    void aNewSelectionReplacesThePreviousOne() {
        UUID host = UUID.randomUUID();
        UUID firstHero = UUID.randomUUID();
        UUID secondHero = UUID.randomUUID();
        Lobby lobby = new Lobby(host);
        lobby.selectHero(host, firstHero);

        lobby.selectHero(host, secondHero);

        assertEquals(Optional.of(secondHero), lobby.getSelectedHeroId(host));
    }

    @Test
    void aMemberWithoutSelectionHasNoHero() {
        UUID host = UUID.randomUUID();
        Lobby lobby = new Lobby(host);

        assertEquals(Optional.empty(), lobby.getSelectedHeroId(host));
    }

    @Test
    void aPlayerWhoIsNotAMemberCannotSelectAHero() {
        Lobby lobby = new Lobby(UUID.randomUUID());

        assertThrows(PlayerNotInLobbyException.class,
                () -> lobby.selectHero(UUID.randomUUID(), UUID.randomUUID()));
    }

    @Test
    void leavingTheLobbyRemovesTheSelectedHero() {
        UUID host = UUID.randomUUID();
        UUID bram = UUID.randomUUID();
        Lobby lobby = new Lobby(host);
        lobby.join(bram);
        lobby.selectHero(bram, UUID.randomUUID());

        lobby.leave(bram);

        assertEquals(Optional.empty(), lobby.getSelectedHeroId(bram));
    }
}

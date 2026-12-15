package lobby.domain;

import lobby.domain.exception.GameAlreadyStartedException;
import lobby.domain.exception.NotEnoughPlayersException;
import lobby.domain.exception.NotHostException;
import lobby.domain.exception.PlayersNotReadyException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LobbyStartGameTest {

    private final UUID host = UUID.randomUUID();
    private final UUID guest = UUID.randomUUID();
    private final UUID hostHero = UUID.randomUUID();
    private final UUID guestHero = UUID.randomUUID();

    @Test
    void theHostStartsTheGameWithOneSeatPerMemberAndTheirSelectedHero() {
        Lobby lobby = readyLobby();

        List<Seat> seats = lobby.seatsForNewGame(host);
        lobby.startGame(host);

        assertEquals(List.of(new Seat(host, hostHero), new Seat(guest, guestHero)), seats);
        assertEquals(LobbyStatus.STARTED, lobby.getStatus());
    }

    @Test
    void aFullLobbyOfFourPlayersCanStart() {
        Lobby lobby = readyLobby();
        for (int i = 0; i < 2; i++) {
            UUID player = UUID.randomUUID();
            lobby.join(player);
            lobby.selectHero(player, UUID.randomUUID());
        }

        assertEquals(4, lobby.seatsForNewGame(host).size());
    }

    @Test
    void checkingTheSeatsDoesNotStartTheGame() {
        Lobby lobby = readyLobby();

        lobby.seatsForNewGame(host);

        assertEquals(LobbyStatus.OPEN, lobby.getStatus());
    }

    @Test
    void onlyTheHostCanStartTheGame() {
        Lobby lobby = readyLobby();

        assertThrows(NotHostException.class, () -> lobby.startGame(guest));
        assertThrows(NotHostException.class, () -> lobby.startGame(UUID.randomUUID()));
        assertEquals(LobbyStatus.OPEN, lobby.getStatus());
    }

    @Test
    void aLobbyWithASinglePlayerCannotStart() {
        Lobby lobby = new Lobby(host);
        lobby.selectHero(host, hostHero);

        assertThrows(NotEnoughPlayersException.class, () -> lobby.startGame(host));
        assertEquals(LobbyStatus.OPEN, lobby.getStatus());
    }

    @Test
    void everyMemberMustHaveSelectedAHero() {
        Lobby lobby = new Lobby(host);
        lobby.join(guest);
        lobby.selectHero(host, hostHero);

        PlayersNotReadyException exception =
                assertThrows(PlayersNotReadyException.class, () -> lobby.startGame(host));

        assertEquals(List.of(guest), exception.getPlayersWithoutHero());
        assertEquals(LobbyStatus.OPEN, lobby.getStatus());
    }

    @Test
    void aStartedGameCannotBeStartedAgain() {
        Lobby lobby = readyLobby();
        lobby.startGame(host);

        assertThrows(GameAlreadyStartedException.class, () -> lobby.startGame(host));
    }

    @Test
    void theHostCheckComesBeforeTheOtherRules() {
        Lobby lobby = new Lobby(host);

        assertThrows(NotHostException.class, () -> lobby.startGame(guest));
    }

    @Test
    void afterTheStartNobodyCanJoinLeaveOrChangeTheirHero() {
        Lobby lobby = readyLobby();
        lobby.startGame(host);

        assertThrows(GameAlreadyStartedException.class, () -> lobby.join(UUID.randomUUID()));
        assertThrows(GameAlreadyStartedException.class, () -> lobby.leave(guest));
        assertThrows(GameAlreadyStartedException.class, () -> lobby.selectHero(guest, UUID.randomUUID()));
        assertEquals(List.of(host, guest), lobby.getMemberIds());
        assertEquals(guestHero, lobby.getSelectedHeroId(guest).orElseThrow());
    }

    private Lobby readyLobby() {
        Lobby lobby = new Lobby(host);
        lobby.join(guest);
        lobby.selectHero(host, hostHero);
        lobby.selectHero(guest, guestHero);
        return lobby;
    }
}

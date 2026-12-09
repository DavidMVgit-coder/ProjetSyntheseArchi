package game.domain;

import game.domain.exception.InvalidGameException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GameTest {

    private static final GameId ID = new GameId("g-1");
    private static final UUID LOBBY = UUID.randomUUID();

    @Test
    void aNewGameIsInProgressWithItsParticipantsAtFullHealth() {
        List<Participant> participants = participants(2);

        Game game = new Game(ID, LOBBY, participants);

        assertEquals(GameStatus.IN_PROGRESS, game.getStatus());
        assertEquals(ID, game.getId());
        assertEquals(LOBBY, game.getLobbyId());
        assertEquals(participants, game.getParticipants());
        for (Participant participant : game.getParticipants()) {
            assertEquals(participant.getMaxHitPoints(), participant.getCurrentHitPoints());
        }
    }

    @Test
    void aParticipantAtFullHealthIsNotEliminated() {
        List<Participant> participants = participants(2);
        Game game = new Game(ID, LOBBY, participants);

        assertFalse(participants.get(0).isEliminated());
        assertFalse(game.isEliminated(participants.get(0).getHeroId()));
    }

    @Test
    void aHeroWhoDoesNotParticipateIsNotEliminated() {
        Game game = new Game(ID, LOBBY, participants(2));

        assertFalse(game.isEliminated(UUID.randomUUID()));
    }

    @Test
    void acceptsFromTwoToFourParticipants() {
        assertEquals(2, new Game(ID, LOBBY, participants(2)).getParticipants().size());
        assertEquals(4, new Game(ID, LOBBY, participants(4)).getParticipants().size());
    }

    @Test
    void rejectsFewerThanTwoOrMoreThanFourParticipants() {
        assertThrows(InvalidGameException.class, () -> new Game(ID, LOBBY, participants(0)));
        assertThrows(InvalidGameException.class, () -> new Game(ID, LOBBY, participants(1)));
        assertThrows(InvalidGameException.class, () -> new Game(ID, LOBBY, participants(5)));
    }

    @Test
    void aPlayerCannotParticipateTwice() {
        UUID player = UUID.randomUUID();
        List<Participant> participants = List.of(
                Participant.withFullHealth(player, UUID.randomUUID(), "Aria", 11),
                Participant.withFullHealth(player, UUID.randomUUID(), "Bram", 12));

        assertThrows(InvalidGameException.class, () -> new Game(ID, LOBBY, participants));
    }

    @Test
    void aHeroCannotParticipateTwice() {
        UUID hero = UUID.randomUUID();
        List<Participant> participants = List.of(
                Participant.withFullHealth(UUID.randomUUID(), hero, "Aria", 11),
                Participant.withFullHealth(UUID.randomUUID(), hero, "Aria", 11));

        assertThrows(InvalidGameException.class, () -> new Game(ID, LOBBY, participants));
    }

    @Test
    void theParticipantsCannotBeChangedFromOutside() {
        List<Participant> participants = new ArrayList<>(participants(2));
        Game game = new Game(ID, LOBBY, participants);

        participants.clear();

        assertEquals(2, game.getParticipants().size());
        assertThrows(UnsupportedOperationException.class, () -> game.getParticipants().clear());
    }

    @Test
    void aParticipantNeedsAHeroNameAndPositiveHitPoints() {
        UUID player = UUID.randomUUID();
        UUID hero = UUID.randomUUID();

        assertThrows(InvalidGameException.class, () -> Participant.withFullHealth(player, hero, " ", 11));
        assertThrows(InvalidGameException.class, () -> Participant.withFullHealth(player, hero, "Aria", 0));
    }

    @Test
    void aGameIdFollowsTheGNumberFormat() {
        assertEquals("g-5", GameId.fromSequence(5).value());
        assertThrows(InvalidGameException.class, () -> new GameId("5"));
        assertThrows(InvalidGameException.class, () -> new GameId("g-0"));
        assertThrows(InvalidGameException.class, () -> new GameId(null));
    }

    private static List<Participant> participants(int count) {
        List<Participant> participants = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            participants.add(Participant.withFullHealth(UUID.randomUUID(), UUID.randomUUID(), "Heros", 10 + i));
        }
        return participants;
    }
}

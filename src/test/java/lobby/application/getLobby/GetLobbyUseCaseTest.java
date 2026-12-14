package lobby.application.getLobby;

import lobby.application.LobbyNotFoundException;
import lobby.application.port.LobbyRepository;
import lobby.domain.Lobby;
import lobby.infrastructure.InMemoryLobbyRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GetLobbyUseCaseTest {

    private final LobbyRepository repository = new InMemoryLobbyRepository();
    private final GetLobbyUseCase useCase = new GetLobbyUseCase(repository);

    @Test
    void returnsTheDetailOfALobby() {
        UUID hostId = UUID.randomUUID();
        UUID guestId = UUID.randomUUID();
        Lobby lobby = new Lobby(hostId);
        lobby.join(guestId);
        repository.create(lobby);

        GetLobbyOutput output = useCase.execute(lobby.getId());

        assertEquals(lobby.getId(), output.id());
        assertEquals(hostId, output.hostId());
        assertEquals(List.of(hostId, guestId), output.memberIds());
        assertEquals(4, output.capacity());
        assertEquals(2, output.availableSlots());
        assertEquals("OPEN", output.status());
    }

    @Test
    void stillShowsAFullLobbyWhenRequestedById() {
        Lobby lobby = new Lobby(UUID.randomUUID());
        for (int i = 1; i < 4; i++) {
            lobby.join(UUID.randomUUID());
        }
        repository.create(lobby);

        assertEquals(0, useCase.execute(lobby.getId()).availableSlots());
    }

    @Test
    void rejectsAnUnknownLobby() {
        assertThrows(LobbyNotFoundException.class, () -> useCase.execute(UUID.randomUUID()));
    }
}

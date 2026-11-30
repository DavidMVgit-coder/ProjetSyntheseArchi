package lobby.application.listLobbies;

import lobby.application.port.LobbyRepository;
import lobby.domain.Lobby;
import lobby.infrastructure.InMemoryLobbyRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ListLobbiesUseCaseTest {

    private static final int CAPACITY = 4;

    private final LobbyRepository repository = new InMemoryLobbyRepository();
    private final ListLobbiesUseCase useCase = new ListLobbiesUseCase(repository);

    @Test
    void listsOpenLobbiesWithHostAndPlayerCount() {
        UUID hostId = UUID.randomUUID();
        Lobby lobby = new Lobby(hostId);
        lobby.join(UUID.randomUUID());
        repository.create(lobby);

        List<LobbySummaryOutput> result = useCase.execute();

        assertEquals(List.of(new LobbySummaryOutput(lobby.getId(), hostId, 2, CAPACITY)), result);
    }

    @Test
    void returnsAnEmptyListWhenThereIsNoLobby() {
        assertTrue(useCase.execute().isEmpty());
    }

    @Test
    void hidesFullLobbies() {
        Lobby full = new Lobby(UUID.randomUUID());
        for (int i = 1; i < CAPACITY; i++) {
            full.join(UUID.randomUUID());
        }
        repository.create(full);

        assertTrue(useCase.execute().isEmpty());
    }

    @Test
    void hidesClosedLobbies() {
        UUID hostId = UUID.randomUUID();
        Lobby lobby = new Lobby(hostId);
        repository.create(lobby);
        lobby.leave(hostId);
        repository.save(lobby);

        assertTrue(useCase.execute().isEmpty());
    }
}

package lobby.application.getLobby;

import lobby.application.LobbyNotFoundException;
import lobby.application.LobbyOutput;
import lobby.application.LobbyOutputMapper;
import lobby.application.port.HeroSummary;
import lobby.application.port.LobbyRepository;
import lobby.domain.Lobby;
import lobby.infrastructure.InMemoryHeroCatalog;
import lobby.infrastructure.InMemoryLobbyRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GetLobbyUseCaseTest {

    private final LobbyRepository repository = new InMemoryLobbyRepository();
    private final InMemoryHeroCatalog heroCatalog = new InMemoryHeroCatalog();
    private final GetLobbyUseCase useCase = new GetLobbyUseCase(repository, new LobbyOutputMapper(
            playerId -> Optional.of("pseudo-" + playerId), heroCatalog));

    @Test
    void returnsTheDetailOfALobby() {
        UUID hostId = UUID.randomUUID();
        UUID guestId = UUID.randomUUID();
        Lobby lobby = new Lobby(hostId);
        lobby.join(guestId);
        repository.create(lobby);

        LobbyOutput output = useCase.execute(lobby.getId());

        assertEquals(lobby.getId(), output.id());
        assertEquals(hostId, output.hostId());
        assertEquals(List.of(
                new LobbyOutput.Member(hostId, "pseudo-" + hostId, null),
                new LobbyOutput.Member(guestId, "pseudo-" + guestId, null)), output.players());
        assertEquals(2, output.availableSeats());
        assertEquals("OPEN", output.state());
    }

    @Test
    void showsTheHeroSelectedByAPlayer() {
        UUID hostId = UUID.randomUUID();
        UUID heroId = UUID.randomUUID();
        heroCatalog.add(new HeroSummary(heroId, "Thorin", Optional.of(hostId)));
        Lobby lobby = new Lobby(hostId);
        lobby.selectHero(hostId, heroId);
        repository.create(lobby);

        LobbyOutput output = useCase.execute(lobby.getId());

        assertEquals(new LobbyOutput.SelectedHero(heroId, "Thorin"), output.players().getFirst().hero());
    }

    @Test
    void stillShowsAFullLobbyWhenRequestedById() {
        Lobby lobby = new Lobby(UUID.randomUUID());
        for (int i = 1; i < 4; i++) {
            lobby.join(UUID.randomUUID());
        }
        repository.create(lobby);

        assertEquals(0, useCase.execute(lobby.getId()).availableSeats());
    }

    @Test
    void rejectsAnUnknownLobby() {
        assertThrows(LobbyNotFoundException.class, () -> useCase.execute(UUID.randomUUID()));
    }
}

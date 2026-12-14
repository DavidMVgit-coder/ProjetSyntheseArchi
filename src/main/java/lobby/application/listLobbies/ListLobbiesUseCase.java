package lobby.application.listLobbies;

import lobby.application.port.LobbyRepository;
import lobby.domain.Lobby;

import java.util.List;
import java.util.Objects;

public class ListLobbiesUseCase {

    private final LobbyRepository repository;

    public ListLobbiesUseCase(LobbyRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public List<LobbySummaryOutput> execute() {
        return repository.findAll().stream()
                .filter(Lobby::isJoinable)
                .map(lobby -> new LobbySummaryOutput(
                        lobby.getId(),
                        lobby.getHostId(),
                        lobby.getMemberIds().size(),
                        lobby.getCapacity()))
                .toList();
    }
}

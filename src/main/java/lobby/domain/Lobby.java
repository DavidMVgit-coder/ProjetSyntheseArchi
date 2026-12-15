package lobby.domain;

import lobby.domain.exception.AlreadyMemberException;
import lobby.domain.exception.GameAlreadyStartedException;
import lobby.domain.exception.LobbyFullException;
import lobby.domain.exception.NotEnoughPlayersException;
import lobby.domain.exception.NotHostException;
import lobby.domain.exception.PlayerNotInLobbyException;
import lobby.domain.exception.PlayersNotReadyException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class Lobby {

    private static final int CAPACITY = 4;
    private static final int MIN_PLAYERS_TO_START = 2;

    private final UUID id;
    private UUID hostId;
    private final List<UUID> memberIds = new ArrayList<>();
    private final Map<UUID, UUID> selectedHeroIds = new HashMap<>();
    private LobbyStatus status;

    public Lobby(UUID hostId) {
        this.hostId = Objects.requireNonNull(hostId, "L'identifiant de l'hôte est obligatoire.");
        this.id = UUID.randomUUID();
        this.memberIds.add(hostId);
        this.status = LobbyStatus.OPEN;
    }

    private Lobby(Lobby source) {
        this.id = source.id;
        this.hostId = source.hostId;
        this.memberIds.addAll(source.memberIds);
        this.selectedHeroIds.putAll(source.selectedHeroIds);
        this.status = source.status;
    }

    public Lobby copy() {
        return new Lobby(this);
    }

    public void join(UUID playerId) {
        Objects.requireNonNull(playerId, "L'identifiant du joueur est obligatoire.");

        if (status == LobbyStatus.CLOSED) {
            throw new NoSuchElementException("Le lobby est fermé.");
        }
        if (status == LobbyStatus.STARTED) {
            throw new GameAlreadyStartedException();
        }
        if (memberIds.contains(playerId)) {
            throw new AlreadyMemberException(playerId);
        }
        if (!isJoinable()) {
            throw new LobbyFullException();
        }

        memberIds.add(playerId);
    }

    public void leave(UUID playerId) {
        if (!memberIds.contains(playerId)) {
            throw new PlayerNotInLobbyException(playerId);
        }

        if (status == LobbyStatus.STARTED) {
            throw new GameAlreadyStartedException();
        }

        memberIds.remove(playerId);
        selectedHeroIds.remove(playerId);

        if (memberIds.isEmpty()) {
            status = LobbyStatus.CLOSED;
            return;
        }

        if (playerId.equals(hostId)) {
            hostId = memberIds.getFirst();
        }
    }

    public boolean isJoinable() {
        return status == LobbyStatus.OPEN && memberIds.size() < CAPACITY;
    }

    public void checkCanSelectHero(UUID playerId) {
        if (!memberIds.contains(playerId)) {
            throw new PlayerNotInLobbyException(playerId);
        }
        if (status == LobbyStatus.STARTED) {
            throw new GameAlreadyStartedException();
        }
    }

    public void selectHero(UUID playerId, UUID heroId) {
        Objects.requireNonNull(heroId, "L'identifiant du héros est obligatoire.");
        checkCanSelectHero(playerId);
        selectedHeroIds.put(playerId, heroId);
    }

    public List<Seat> seatsForNewGame(UUID requesterId) {
        if (!hostId.equals(requesterId)) {
            throw new NotHostException();
        }

        if (status == LobbyStatus.STARTED) {
            throw new GameAlreadyStartedException();
        }

        if (memberIds.size() < MIN_PLAYERS_TO_START) {
            throw new NotEnoughPlayersException(MIN_PLAYERS_TO_START);
        }

        List<UUID> playersWithoutHero = memberIds.stream()
                .filter(memberId -> !selectedHeroIds.containsKey(memberId))
                .toList();
        if (!playersWithoutHero.isEmpty()) {
            throw new PlayersNotReadyException(playersWithoutHero);
        }

        return memberIds.stream()
                .map(memberId -> new Seat(memberId, selectedHeroIds.get(memberId)))
                .toList();
    }

    public void startGame(UUID requesterId) {
        seatsForNewGame(requesterId);
        status = LobbyStatus.STARTED;
    }

    public Optional<UUID> getSelectedHeroId(UUID playerId) {
        return Optional.ofNullable(selectedHeroIds.get(playerId));
    }

    public UUID getId() {
        return id;
    }

    public UUID getHostId() {
        return hostId;
    }

    public List<UUID> getMemberIds() {
        return List.copyOf(memberIds);
    }

    public LobbyStatus getStatus() {
        return status;
    }

    public int getCapacity() {
        return CAPACITY;
    }

    public int getAvailableSlots() {
        return CAPACITY - memberIds.size();
    }
}

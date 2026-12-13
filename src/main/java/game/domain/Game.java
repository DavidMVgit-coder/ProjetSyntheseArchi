package game.domain;

import game.domain.exception.InvalidGameException;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class Game {

    public static final int MIN_PARTICIPANTS = 2;
    public static final int MAX_PARTICIPANTS = 4;

    private final GameId id;
    private final UUID lobbyId;
    private final List<Participant> participants;
    private final GameStatus status;

    public Game(GameId id, UUID lobbyId, List<Participant> participants) {
        this.id = Objects.requireNonNull(id, "L'identifiant de la partie est obligatoire.");
        this.lobbyId = Objects.requireNonNull(lobbyId, "L'identifiant du lobby est obligatoire.");
        this.participants = List.copyOf(Objects.requireNonNull(participants, "Les participants sont obligatoires."));
        validateParticipants(this.participants);
        this.status = GameStatus.IN_PROGRESS;
    }

    private static void validateParticipants(List<Participant> participants) {
        if (participants.size() < MIN_PARTICIPANTS || participants.size() > MAX_PARTICIPANTS) {
            throw new InvalidGameException("Une partie se joue de " + MIN_PARTICIPANTS + " à "
                    + MAX_PARTICIPANTS + " joueurs (reçu : " + participants.size() + ").");
        }

        Set<UUID> players = new HashSet<>();
        Set<UUID> heroes = new HashSet<>();
        for (Participant participant : participants) {
            if (!players.add(participant.getPlayerId())) {
                throw new InvalidGameException("Un joueur ne peut participer qu'une fois à une partie.");
            }
            if (!heroes.add(participant.getHeroId())) {
                throw new InvalidGameException("Un héros ne peut participer qu'une fois à une partie.");
            }
        }
    }

    public boolean isEliminated(UUID heroId) {
        return status == GameStatus.IN_PROGRESS
                && participants.stream()
                        .anyMatch(participant -> participant.getHeroId().equals(heroId) && participant.isEliminated());
    }

    public boolean isPlayedBy(UUID playerId) {
        return participants.stream()
                .anyMatch(participant -> participant.getPlayerId().equals(playerId));
    }

    public GameId getId() {
        return id;
    }

    public UUID getLobbyId() {
        return lobbyId;
    }

    public List<Participant> getParticipants() {
        return participants;
    }

    public GameStatus getStatus() {
        return status;
    }
}

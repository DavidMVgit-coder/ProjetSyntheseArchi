package game.domain;

import game.domain.exception.InvalidAttackException;
import game.domain.exception.InvalidGameException;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class Game {

    public static final int MIN_PARTICIPANTS = 2;
    public static final int MAX_PARTICIPANTS = 4;

    private final GameId id;
    private final UUID lobbyId;
    private volatile List<Participant> participants;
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
                && findParticipant(heroId).map(Participant::isEliminated).orElse(false);
    }

    public Optional<Participant> findParticipant(UUID heroId) {
        return participants.stream().filter(participant -> participant.getHeroId().equals(heroId)).findFirst();
    }

    public synchronized AttackResult attack(UUID attackerId, UUID targetId, UUID playerId,
            Supplier<WeaponAttack.Roll> rollAttack) {
        if (attackerId.equals(targetId)) {
            throw new InvalidAttackException(InvalidAttackException.Reason.SAME_HERO);
        }
        Participant attacker = requireParticipant(attackerId);
        Participant target = requireParticipant(targetId);
        if (!attacker.getPlayerId().equals(playerId)) {
            throw new InvalidAttackException(InvalidAttackException.Reason.ATTACKER_NOT_OWNED);
        }
        if (attacker.isEliminated() || target.isEliminated()) {
            throw new InvalidAttackException(InvalidAttackException.Reason.HERO_ELIMINATED);
        }

        WeaponAttack.Roll roll = rollAttack.get();
        if (roll.damage() == 0) {
            return new AttackResult(roll.hit(), roll.critical(), 0, target.getCurrentHitPoints());
        }

        Participant injured = target.withDamage(roll.damage());
        participants = participants.stream().map(participant -> participant == target ? injured : participant).toList();
        int damageDealt = target.getCurrentHitPoints() - injured.getCurrentHitPoints();
        return new AttackResult(roll.hit(), roll.critical(), damageDealt, injured.getCurrentHitPoints());
    }

    private Participant requireParticipant(UUID heroId) {
        return findParticipant(heroId)
                .orElseThrow(() -> new InvalidAttackException(InvalidAttackException.Reason.DIFFERENT_GAMES));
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

    public record AttackResult(boolean hit, boolean critical, int damage, int targetCurrentHitPoints) {
    }
}

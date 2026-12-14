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
    private List<Participant> participants;
    private GameStatus status;
    private UUID winnerHeroId;

    public Game(GameId id, UUID lobbyId, List<Participant> participants) {
        this.id = Objects.requireNonNull(id, "L'identifiant de la partie est obligatoire.");
        this.lobbyId = Objects.requireNonNull(lobbyId, "L'identifiant du lobby est obligatoire.");
        this.participants = List.copyOf(Objects.requireNonNull(participants, "Les participants sont obligatoires."));
        validateParticipants(this.participants);
        this.status = GameStatus.IN_PROGRESS;
    }

    public synchronized void damage(UUID heroId, int damage) {
        if (damage < 0) {
            throw new IllegalArgumentException("Les dégâts ne peuvent pas être négatifs.");
        }
        if (status == GameStatus.FINISHED) {
            throw new InvalidGameException("La partie est terminée : plus aucune attaque n'est possible.");
        }
        Participant target = findParticipant(heroId)
                .orElseThrow(() -> new InvalidGameException("Ce héros ne participe pas à la partie."));
        applyDamage(target, damage);
    }

    private Participant applyDamage(Participant target, int damage) {
        if (damage == 0) {
            return target;
        }
        Participant injured = target.withDamage(damage);
        participants = participants.stream()
                .map(participant -> participant == target ? injured : participant)
                .toList();
        if (injured.isEliminated()) {
            finishIfOneHeroStanding();
        }
        // H9 rapporte les PV du coup décisif, avant la récupération de fin de partie.
        return injured;
    }

    private void finishIfOneHeroStanding() {
        List<Participant> standing = participants.stream().filter(participant -> !participant.isEliminated()).toList();
        if (standing.size() != 1) {
            return;
        }
        status = GameStatus.FINISHED;
        winnerHeroId = standing.getFirst().getHeroId();
        participants = participants.stream().map(Participant::restored).toList();
    }

    public synchronized Optional<Participant> findParticipant(UUID heroId) {
        return participants.stream().filter(participant -> participant.getHeroId().equals(heroId)).findFirst();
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

    public synchronized boolean isEliminated(UUID heroId) {
        return status == GameStatus.IN_PROGRESS
                && findParticipant(heroId).map(Participant::isEliminated).orElse(false);
    }

    public synchronized AttackResult attack(UUID attackerId, UUID targetId, UUID playerId,
            Supplier<WeaponAttack.Roll> rollAttack) {
        if (!isInProgress()) {
            throw new InvalidAttackException(InvalidAttackException.Reason.HERO_NOT_IN_GAME);
        }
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
        Participant injured = applyDamage(target, roll.damage());
        return new AttackResult(roll.hit(), roll.critical(), roll.damage(), injured.getCurrentHitPoints(), status);
    }

    private Participant requireParticipant(UUID heroId) {
        return findParticipant(heroId)
                .orElseThrow(() -> new InvalidAttackException(InvalidAttackException.Reason.DIFFERENT_GAMES));
    }

    public synchronized boolean isInProgress() {
        return status == GameStatus.IN_PROGRESS;
    }

    public synchronized boolean isPlayedBy(UUID playerId) {
        return participants.stream()
                .anyMatch(participant -> participant.getPlayerId().equals(playerId));
    }

    public GameId getId() {
        return id;
    }

    public UUID getLobbyId() {
        return lobbyId;
    }

    public GameMode getMode() {
        return GameMode.FREE_FOR_ALL;
    }

    public synchronized List<Participant> getParticipants() {
        return participants;
    }

    public synchronized GameStatus getStatus() {
        return status;
    }

    public synchronized Optional<UUID> getWinnerHeroId() {
        return Optional.ofNullable(winnerHeroId);
    }

    public record AttackResult(boolean hit, boolean critical, int damage, int targetCurrentHitPoints,
                               GameStatus gameState) {
    }
}

package game.application.createGame;

import game.application.GameOutput;
import game.application.GameOutputMapper;
import game.application.port.GameRepository;
import game.application.port.HeroStats;
import game.application.port.HeroStatsProvider;
import game.domain.Game;
import game.domain.Participant;

import java.util.List;
import java.util.Objects;

public class CreateGameUseCase {

    private final GameRepository repository;
    private final HeroStatsProvider heroStatsProvider;

    public CreateGameUseCase(GameRepository repository, HeroStatsProvider heroStatsProvider) {
        this.repository = Objects.requireNonNull(repository);
        this.heroStatsProvider = Objects.requireNonNull(heroStatsProvider);
    }

    public GameOutput execute(CreateGameCommand command) {
        Objects.requireNonNull(command, "La commande de création de partie est obligatoire.");

        List<Participant> participants = command.seats().stream()
                .map(this::toParticipant)
                .toList();

        Game game = new Game(repository.nextId(), command.lobbyId(), participants);
        repository.create(game);

        return GameOutputMapper.toOutput(game, heroStatsProvider);
    }

    private Participant toParticipant(CreateGameCommand.Seat seat) {
        HeroStats hero = heroStatsProvider.findById(seat.heroId())
                .orElseThrow(() -> new UnknownGameHeroException(seat.heroId()));
        return Participant.withFullHealth(seat.playerId(), seat.heroId(), hero.name(), hero.maxHitPoints());
    }
}

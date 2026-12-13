package api;

import api.error.ApiExceptionHandler;
import game.api.HeroAttackResource;
import game.application.attackHero.AttackHeroUseCase;
import game.application.checkElimination.CheckHeroEliminationUseCase;
import game.application.createGame.CreateGameUseCase;
import game.application.port.GameRepository;
import game.infrastructure.HeroModuleCombatStatsProvider;
import game.infrastructure.HeroModuleStatsProvider;
import game.infrastructure.InMemoryGameRepository;
import hero.api.EquipmentResource;
import hero.api.HeroResource;
import hero.application.createHero.CreateHeroUseCase;
import hero.application.equipHero.EquipHeroUseCase;
import hero.application.getEquipment.GetEquipmentUseCase;
import hero.application.getHero.GetHeroCombatStatsUseCase;
import hero.application.getHero.GetHeroUseCase;
import hero.application.listEquipment.ListEquipmentUseCase;
import hero.application.port.CombatStatus;
import hero.application.port.HeroRepository;
import hero.application.useItem.UseItemUseCase;
import hero.domain.Dice;
import hero.infrastructure.GameModuleCombatStatus;
import hero.infrastructure.InMemoryEquipmentCatalog;
import hero.infrastructure.InMemoryHeroRepository;
import hero.infrastructure.RandomDice;
import item.api.HeroInventoryResource;
import item.application.addItemToInventory.AddItemToInventoryUseCase;
import lobby.api.LobbyResource;
import lobby.application.createLobby.CreateLobbyUseCase;
import lobby.application.leaveLobby.LeaveLobbyUseCase;
import lobby.application.port.ActiveGames;
import lobby.application.port.HeroCatalog;
import lobby.application.port.LobbyRepository;
import lobby.application.selectHero.SelectHeroUseCase;
import lobby.application.startGame.StartGameUseCase;
import lobby.infrastructure.GameModuleLauncher;
import lobby.infrastructure.InMemoryActiveGames;
import lobby.infrastructure.InMemoryHeroCatalog;
import lobby.infrastructure.InMemoryLobbyRepository;
import org.glassfish.hk2.utilities.binding.AbstractBinder;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.ServerProperties;
import player.api.PlayerResource;
import player.application.createPlayer.CreatePlayerUseCase;
import player.application.getPlayerProfile.GetPlayerProfileUseCase;
import player.application.port.PasswordHasher;
import player.application.port.PlayerRepository;
import player.infrastructure.Argon2PasswordHasher;
import player.infrastructure.InMemoryPlayerRepository;

public class ApiConfiguration extends ResourceConfig {

    public ApiConfiguration() {
        this(new InMemoryHeroCatalog(), new InMemoryActiveGames());
    }

    public ApiConfiguration(HeroCatalog heroCatalog, ActiveGames activeGames) {
        this(new InMemoryHeroRepository(), heroCatalog, activeGames);
    }

    public ApiConfiguration(HeroRepository repository, HeroCatalog heroCatalog, ActiveGames activeGames) {
        this(repository, heroCatalog, activeGames, new InMemoryLobbyRepository());
    }

    public ApiConfiguration(HeroRepository repository, HeroCatalog heroCatalog, ActiveGames activeGames,
            LobbyRepository lobbyRepository) {
        this(repository, heroCatalog, activeGames, lobbyRepository, new InMemoryGameRepository());
    }

    private ApiConfiguration(HeroRepository repository, HeroCatalog heroCatalog, ActiveGames activeGames,
            LobbyRepository lobbyRepository, GameRepository gameRepository) {
        this(repository, heroCatalog, activeGames, lobbyRepository, gameRepository,
                new GameModuleCombatStatus(new CheckHeroEliminationUseCase(gameRepository)));
    }

    public ApiConfiguration(HeroRepository repository, HeroCatalog heroCatalog, ActiveGames activeGames,
            LobbyRepository lobbyRepository, GameRepository gameRepository, CombatStatus combatStatus) {
        this(repository, heroCatalog, activeGames, lobbyRepository, gameRepository, combatStatus, new RandomDice());
    }

    ApiConfiguration(HeroRepository repository, HeroCatalog heroCatalog, ActiveGames activeGames,
            LobbyRepository lobbyRepository, GameRepository gameRepository, CombatStatus combatStatus, Dice dice) {
        property(ServerProperties.WADL_FEATURE_DISABLE, true);
        GetHeroUseCase getHeroUseCase = new GetHeroUseCase(repository);
        CreateGameUseCase createGameUseCase = new CreateGameUseCase(
                gameRepository, new HeroModuleStatsProvider(getHeroUseCase));
        AttackHeroUseCase attackHeroUseCase = new AttackHeroUseCase(gameRepository,
                new HeroModuleCombatStatsProvider(new GetHeroCombatStatsUseCase(repository)), dice::roll);
        InMemoryEquipmentCatalog equipmentCatalog = new InMemoryEquipmentCatalog();
        PlayerRepository playerRepository = new InMemoryPlayerRepository();
        PasswordHasher passwordHasher = new Argon2PasswordHasher();

        register(new AbstractBinder() {
            @Override
            protected void configure() {
                bind(new CreateHeroUseCase(repository)).to(CreateHeroUseCase.class);
                bind(new EquipHeroUseCase(repository, equipmentCatalog)).to(EquipHeroUseCase.class);
                bind(new ListEquipmentUseCase(equipmentCatalog)).to(ListEquipmentUseCase.class);
                bind(new GetEquipmentUseCase(equipmentCatalog)).to(GetEquipmentUseCase.class);
                bind(new UseItemUseCase(repository, equipmentCatalog, combatStatus, dice))
                        .to(UseItemUseCase.class);
                bind(attackHeroUseCase).to(AttackHeroUseCase.class);
                bind(getHeroUseCase).to(GetHeroUseCase.class);
                bind(new AddItemToInventoryUseCase(repository)).to(AddItemToInventoryUseCase.class);
                bind(new CreateLobbyUseCase(lobbyRepository)).to(CreateLobbyUseCase.class);
                bind(new LeaveLobbyUseCase(lobbyRepository)).to(LeaveLobbyUseCase.class);
                bind(new SelectHeroUseCase(lobbyRepository, heroCatalog, activeGames)).to(SelectHeroUseCase.class);
                bind(new StartGameUseCase(lobbyRepository, new GameModuleLauncher(createGameUseCase)))
                        .to(StartGameUseCase.class);
                bind(new CreatePlayerUseCase(playerRepository, passwordHasher)).to(CreatePlayerUseCase.class);
                bind(new GetPlayerProfileUseCase(playerRepository)).to(GetPlayerProfileUseCase.class);
            }
        });

        register(EquipmentResource.class);
        register(HeroAttackResource.class);
        register(HeroResource.class);
        register(HeroInventoryResource.class);
        register(LobbyResource.class);
        register(PlayerResource.class);
        register(ApiExceptionHandler.class);
        register(JsonConfiguration.class);
        register(JacksonFeature.withoutExceptionMappers());
    }
}

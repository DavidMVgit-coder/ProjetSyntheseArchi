package api;

import api.error.ApiExceptionHandler;
import api.security.BearerTokenFilter;
import game.api.GameResource;
import game.api.HeroAttackResource;
import game.application.attackHero.AttackHeroUseCase;
import game.application.checkElimination.CheckHeroEliminationUseCase;
import game.application.checkHeroInGame.CheckHeroInGameUseCase;
import game.application.createGame.CreateGameUseCase;
import game.application.getGame.GetGameUseCase;
import game.application.healHero.HealHeroInGameUseCase;
import game.application.port.GameRepository;
import game.infrastructure.HeroModuleCombatStatsProvider;
import game.infrastructure.HeroModuleRewardWriter;
import game.infrastructure.HeroModuleStatsProvider;
import game.infrastructure.InMemoryGameRepository;
import hero.api.EquipmentResource;
import hero.api.HeroInventoryResource;
import hero.api.HeroResource;
import hero.application.addItemToInventory.AddItemToInventoryUseCase;
import hero.application.createHero.CreateHeroUseCase;
import hero.application.equipHero.EquipHeroUseCase;
import hero.application.getEquipment.GetEquipmentUseCase;
import hero.application.getHero.GetHeroCombatStatsUseCase;
import hero.application.getHero.GetHeroUseCase;
import hero.application.listHeroes.ListHeroesUseCase;
import hero.application.listEquipment.ListEquipmentUseCase;
import hero.application.port.CombatStatus;
import hero.application.port.HeroRepository;
import hero.application.rewardHero.RewardHeroUseCase;
import hero.application.unequipHero.UnequipHeroUseCase;
import hero.application.useItem.UseItemUseCase;
import hero.domain.Dice;
import hero.infrastructure.GameModuleCombatStatus;
import hero.infrastructure.GameModuleHealing;
import hero.infrastructure.InMemoryEquipmentCatalog;
import hero.infrastructure.InMemoryHeroRepository;
import hero.infrastructure.RandomDice;
import lobby.api.LobbyResource;
import lobby.application.LobbyOutputMapper;
import lobby.application.createLobby.CreateLobbyUseCase;
import lobby.application.getLobby.GetLobbyUseCase;
import lobby.application.joinLobby.JoinLobbyUseCase;
import lobby.application.leaveLobby.LeaveLobbyUseCase;
import lobby.application.listLobbies.ListLobbiesUseCase;
import lobby.application.port.ActiveGames;
import lobby.application.port.HeroCatalog;
import lobby.application.port.HeroSummary;
import lobby.application.port.LobbyRepository;
import lobby.application.selectHero.SelectHeroUseCase;
import lobby.application.startGame.StartGameUseCase;
import lobby.infrastructure.GameModuleLauncher;
import lobby.infrastructure.GameModuleActiveGames;
import lobby.infrastructure.InMemoryLobbyRepository;
import org.glassfish.hk2.utilities.binding.AbstractBinder;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.ServerProperties;
import player.api.PlayerResource;
import player.api.SessionResource;
import player.application.createPlayer.CreatePlayerUseCase;
import player.application.getPlayerProfile.GetPlayerProfileUseCase;
import player.application.login.LoginUseCase;
import player.application.port.PasswordHasher;
import player.application.port.PlayerRepository;
import player.application.port.TokenService;
import player.infrastructure.Argon2PasswordHasher;
import player.infrastructure.InMemoryPlayerRepository;
import player.infrastructure.InMemoryTokenService;

public class ApiConfiguration extends ResourceConfig {

    public ApiConfiguration() {
        this(new InMemoryGameRepository());
    }

    private ApiConfiguration(GameRepository gameRepository) {
        this(new InMemoryHeroRepository(), gameRepository);
    }

    private ApiConfiguration(HeroRepository heroRepository, GameRepository gameRepository) {
        this(heroRepository,
                heroId -> heroRepository.fetchById(heroId)
                        .map(hero -> new HeroSummary(hero.getHeroId(), hero.getName().getValue(),
                                hero.getOwnerId().orElse(null))),
                new GameModuleActiveGames(new CheckHeroInGameUseCase(gameRepository)),
                new InMemoryLobbyRepository(), gameRepository);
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
        InMemoryEquipmentCatalog equipmentCatalog = new InMemoryEquipmentCatalog();
        GetHeroUseCase getHeroUseCase = new GetHeroUseCase(repository, equipmentCatalog);
        HeroModuleStatsProvider heroStatsProvider = new HeroModuleStatsProvider(getHeroUseCase);
        CreateGameUseCase createGameUseCase = new CreateGameUseCase(gameRepository, heroStatsProvider);
        AttackHeroUseCase attackHeroUseCase = new AttackHeroUseCase(gameRepository,
                new HeroModuleCombatStatsProvider(new GetHeroCombatStatsUseCase(repository)),
                new HeroModuleRewardWriter(new RewardHeroUseCase(repository, equipmentCatalog)), dice::roll);
        PlayerRepository playerRepository = new InMemoryPlayerRepository();
        PasswordHasher passwordHasher = new Argon2PasswordHasher();
        TokenService tokenService = new InMemoryTokenService();
        LobbyOutputMapper lobbyOutputMapper = new LobbyOutputMapper(
                playerId -> playerRepository.findById(playerId).map(player -> player.getPseudonym().getValue()),
                heroCatalog);

        register(new AbstractBinder() {
            @Override
            protected void configure() {
                bind(new CreateHeroUseCase(repository, equipmentCatalog)).to(CreateHeroUseCase.class);
                bind(new ListHeroesUseCase(repository, equipmentCatalog)).to(ListHeroesUseCase.class);
                bind(getHeroUseCase).to(GetHeroUseCase.class);
                bind(new EquipHeroUseCase(repository, equipmentCatalog)).to(EquipHeroUseCase.class);
                bind(new UnequipHeroUseCase(repository, combatStatus, equipmentCatalog)).to(UnequipHeroUseCase.class);
                bind(new AddItemToInventoryUseCase(repository, equipmentCatalog)).to(AddItemToInventoryUseCase.class);
                bind(new UseItemUseCase(repository, equipmentCatalog, combatStatus,
                        new GameModuleHealing(new HealHeroInGameUseCase(gameRepository)), dice))
                        .to(UseItemUseCase.class);
                bind(new ListEquipmentUseCase(equipmentCatalog)).to(ListEquipmentUseCase.class);
                bind(new GetEquipmentUseCase(equipmentCatalog)).to(GetEquipmentUseCase.class);

                bind(new GetGameUseCase(gameRepository, heroStatsProvider)).to(GetGameUseCase.class);
                bind(attackHeroUseCase).to(AttackHeroUseCase.class);

                bind(new CreateLobbyUseCase(lobbyRepository, lobbyOutputMapper)).to(CreateLobbyUseCase.class);
                bind(new ListLobbiesUseCase(lobbyRepository)).to(ListLobbiesUseCase.class);
                bind(new GetLobbyUseCase(lobbyRepository, lobbyOutputMapper)).to(GetLobbyUseCase.class);
                bind(new JoinLobbyUseCase(lobbyRepository, lobbyOutputMapper)).to(JoinLobbyUseCase.class);
                bind(new LeaveLobbyUseCase(lobbyRepository)).to(LeaveLobbyUseCase.class);
                bind(new SelectHeroUseCase(lobbyRepository, heroCatalog, activeGames, lobbyOutputMapper))
                        .to(SelectHeroUseCase.class);
                bind(new StartGameUseCase(lobbyRepository, new GameModuleLauncher(createGameUseCase)))
                        .to(StartGameUseCase.class);

                bind(new CreatePlayerUseCase(playerRepository, passwordHasher)).to(CreatePlayerUseCase.class);
                bind(new GetPlayerProfileUseCase(playerRepository)).to(GetPlayerProfileUseCase.class);
                bind(new LoginUseCase(playerRepository, passwordHasher, tokenService)).to(LoginUseCase.class);
            }
        });

        register(EquipmentResource.class);
        register(GameResource.class);
        register(HeroAttackResource.class);
        register(HeroResource.class);
        register(HeroInventoryResource.class);
        register(LobbyResource.class);
        register(PlayerResource.class);
        register(SessionResource.class);
        register(new BearerTokenFilter(tokenService));
        register(ApiExceptionHandler.class);
        register(JsonConfiguration.class);
        register(JacksonFeature.withoutExceptionMappers());
    }
}

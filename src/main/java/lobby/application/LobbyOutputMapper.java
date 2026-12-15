package lobby.application;

import lobby.application.port.HeroCatalog;
import lobby.application.port.HeroSummary;
import lobby.application.port.PlayerDirectory;
import lobby.domain.Lobby;

import java.util.Objects;
import java.util.UUID;

public class LobbyOutputMapper {

    private final PlayerDirectory playerDirectory;
    private final HeroCatalog heroCatalog;

    public LobbyOutputMapper(PlayerDirectory playerDirectory, HeroCatalog heroCatalog) {
        this.playerDirectory = Objects.requireNonNull(playerDirectory);
        this.heroCatalog = Objects.requireNonNull(heroCatalog);
    }

    public LobbyOutput toOutput(Lobby lobby) {
        return new LobbyOutput(
                lobby.getId(),
                lobby.getStatus().name(),
                lobby.getHostId(),
                lobby.getMemberIds().stream().map(memberId -> member(lobby, memberId)).toList(),
                lobby.getAvailableSlots());
    }

    private LobbyOutput.Member member(Lobby lobby, UUID playerId) {
        LobbyOutput.SelectedHero hero = lobby.getSelectedHeroId(playerId)
                .map(heroId -> new LobbyOutput.SelectedHero(heroId,
                        heroCatalog.findById(heroId).map(HeroSummary::name).orElse(null)))
                .orElse(null);
        return new LobbyOutput.Member(playerId, playerDirectory.findPseudonym(playerId).orElse(null), hero);
    }
}

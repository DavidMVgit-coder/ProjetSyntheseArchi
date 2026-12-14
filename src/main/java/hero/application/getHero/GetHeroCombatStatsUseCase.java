package hero.application.getHero;

import hero.application.port.HeroRepository;
import hero.domain.Characteristic;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class GetHeroCombatStatsUseCase {

    private final HeroRepository heroRepository;

    public GetHeroCombatStatsUseCase(HeroRepository heroRepository) {
        this.heroRepository = Objects.requireNonNull(heroRepository);
    }

    public Optional<Output> execute(UUID heroId) {
        return heroRepository.fetchById(heroId).map(hero -> new Output(
                hero.getOwnerId(),
                hero.getWeaponId(),
                hero.getCharacteristics().getModifier(Characteristic.STRENGTH),
                hero.getCharacteristics().getModifier(Characteristic.DEXTERITY),
                hero.getArmorClass()));
    }

    public record Output(Optional<UUID> ownerId, Optional<String> weaponId, int strengthModifier,
                         int dexterityModifier, int armorClass) {
    }
}

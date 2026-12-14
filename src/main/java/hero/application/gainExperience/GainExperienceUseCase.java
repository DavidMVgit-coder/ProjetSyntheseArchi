package hero.application.gainExperience;

import hero.application.getHero.HeroNotFoundException;
import hero.application.port.HeroRepository;
import hero.domain.ExperienceGain;
import hero.domain.Hero;
import hero.domain.HealthPoints;
import hero.domain.Progression;

import java.util.Objects;
import java.util.UUID;

public class GainExperienceUseCase {

    private final HeroRepository heroRepository;

    public GainExperienceUseCase(HeroRepository heroRepository) {
        this.heroRepository = Objects.requireNonNull(heroRepository);
    }

    public GainExperienceOutput rewardElimination(UUID heroId) {
        Objects.requireNonNull(heroId, "L'identifiant du héros est obligatoire.");

        Hero hero = heroRepository.fetchById(heroId)
                .orElseThrow(() -> new HeroNotFoundException(heroId.toString()));

        synchronized (hero) {
            ExperienceGain gain = hero.rewardElimination();
            heroRepository.save(hero);

            Progression progression = hero.getProgression();
            HealthPoints healthPoints = hero.getHealthPoints();
            return new GainExperienceOutput(
                    gain.experienceGained(),
                    gain.levelsGained(),
                    gain.hitPointsGained(),
                    progression.getLevel(),
                    progression.getExperience(),
                    healthPoints.getCurrent(),
                    healthPoints.getMaximum());
        }
    }
}

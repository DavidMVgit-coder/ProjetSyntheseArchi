package hero.application.gainExperience;

public record GainExperienceOutput(
        int experienceGained,
        int levelsGained,
        int hitPointsGained,
        int level,
        int experience,
        int currentHitPoints,
        int maxHitPoints) {
}

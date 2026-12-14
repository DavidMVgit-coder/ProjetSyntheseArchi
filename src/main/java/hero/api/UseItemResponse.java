package hero.api;

import hero.application.useItem.UseItemOutput;

public record UseItemResponse(String equipmentId, int healed, HitPoints hitPoints) {

    public record HitPoints(int current, int max) {
    }

    public static UseItemResponse from(UseItemOutput output) {
        return new UseItemResponse(output.equipmentId(), output.healed(),
                new HitPoints(output.currentHitPoints(), output.maxHitPoints()));
    }
}

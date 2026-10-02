package pulpronin.fx;

import pulpronin.util.MathUtil;

/**
 * Controls the flow of game time. Several effects can request slow motion at once (a big combo, the Frost
 * power-up, a bomb about to explode); the slowest request wins, and the time scale eases smoothly toward it
 * so the change feels cinematic instead of abrupt.
 */
public final class TimeWarp {
    private double scale = 1;
    private double comboTimer, comboScale = 1;
    private double frostTimer;
    private double dramaTimer, dramaScale = 1;

    /** Slow motion triggered by big combos; duration in real seconds. */
    public void comboSlowMo(double s, double realSeconds) {
        comboScale = s;
        comboTimer = Math.max(comboTimer, realSeconds);
    }

    public void frost(double realSeconds) {
        frostTimer = realSeconds;
    }

    /** Dramatic near-freeze (bomb detonation, final miss). */
    public void drama(double s, double realSeconds) {
        dramaScale = s;
        dramaTimer = realSeconds;
    }

    public void update(double realDt) {
        comboTimer = Math.max(0, comboTimer - realDt);
        frostTimer = Math.max(0, frostTimer - realDt);
        dramaTimer = Math.max(0, dramaTimer - realDt);
        double target = 1;
        if (comboTimer > 0) target = Math.min(target, comboScale);
        if (frostTimer > 0) target = Math.min(target, 0.5);
        if (dramaTimer > 0) target = Math.min(target, dramaScale);
        double rate = target < scale ? 12 : 3.2;
        scale = MathUtil.approach(scale, target, rate, realDt);
    }

    public double scale() {
        return scale;
    }

    public double frostRemaining() {
        return frostTimer;
    }

    /** 0 at normal speed, approaching 1 in deep slow motion (drives the slow-mo vignette). */
    public double slowAmount() {
        return MathUtil.clamp01((1 - scale) / 0.7);
    }

    public void reset() {
        scale = 1;
        comboTimer = frostTimer = dramaTimer = 0;
    }
}

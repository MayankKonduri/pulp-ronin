package pulpronin.core;

/**
 * Score, lives and end-of-round statistics for the current run.
 */
public final class ScoreKeeper {
    public static final int MAX_LIVES = 3;

    public int score;
    public int lives = MAX_LIVES;
    public int sliced;
    public int missed;
    public int bestCombo;
    public int powerUps;
    public double elapsed;
    /** Score shown in the HUD; it rolls up toward the real score for a satisfying count. */
    public double displayed;
    /** Short-lived pulse used to bump the score text when points arrive. */
    public double bump;

    public void reset() {
        score = 0;
        lives = MAX_LIVES;
        sliced = missed = bestCombo = powerUps = 0;
        elapsed = 0;
        displayed = 0;
        bump = 0;
    }

    public void add(int points) {
        score += points;
        bump = 1;
    }

    public void update(double realDt) {
        double diff = score - displayed;
        displayed += diff * Math.min(1, realDt * 12);
        if (Math.abs(score - displayed) < 0.05) displayed = score;
        bump = Math.max(0, bump - realDt * 4);
    }

    public int accuracyPercent() {
        int total = sliced + missed;
        return total == 0 ? 100 : (int) Math.round(100.0 * sliced / total);
    }
}

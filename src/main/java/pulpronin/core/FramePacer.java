package pulpronin.core;

/**
 * Turns raw frame timestamps into smooth simulation time steps.
 *
 * <p>On Windows, JavaFX schedules pulses every 16 ms (62.5 Hz) while a typical display refreshes at 60 Hz with
 * vsync. The pulses therefore drift against the display, and every ~0.4 s one timestamp gap reads 32 ms even
 * though frames keep reaching the screen at a steady 60 Hz. Feeding those raw gaps to the physics makes motion
 * visibly hitch. This pacer advances the game by the <em>average</em> frame time instead, and repays any
 * difference from real time gradually over the following frames, so motion stays silky while the game clock
 * never drifts away from the wall clock.
 */
public final class FramePacer {
    private static final double MAX_STEP = 0.05;
    private double average = 1 / 60.0;
    private double debt;

    /** @param rawSeconds time since the previous frame according to the frame timestamps */
    public double next(double rawSeconds) {
        if (rawSeconds <= 0) return average;
        if (rawSeconds > 0.25) {
            // A real stall (window drag, breakpoint, system hiccup): skip ahead rather than fast-forward.
            debt = 0;
            return MAX_STEP;
        }
        average += (rawSeconds - average) * 0.08;
        debt += rawSeconds - average;
        double repay = debt * 0.06;
        debt -= repay;
        return Math.max(0, Math.min(MAX_STEP, average + repay));
    }
}

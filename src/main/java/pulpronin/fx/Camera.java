package pulpronin.fx;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import pulpronin.gfx.Noise;
import pulpronin.gfx.View;

/**
 * Screen shake and full-screen flashes.
 *
 * <p>Shake uses the "trauma" model: events add trauma (0..1), trauma decays over time, and the actual offset
 * is proportional to trauma squared, so small bumps are subtle while explosions are violent. Offsets come from
 * smooth Perlin noise rather than random jumps, which looks like a camera being jolted instead of jitter.
 */
public final class Camera {
    private double trauma;
    private double time;
    private double flash;
    private double flashDecay = 2;
    private Color flashColor = Color.WHITE;

    public void addTrauma(double amount) {
        trauma = Math.min(1, trauma + amount);
    }

    /** Starts a flash of the given opacity that fades out at {@code decay} opacity per second. */
    public void flash(double alpha, Color color, double decay) {
        if (alpha >= flash) {
            flash = alpha;
            flashColor = color;
            flashDecay = decay;
        }
    }

    public void update(double realDt) {
        time += realDt;
        trauma = Math.max(0, trauma - realDt * 1.3);
        flash = Math.max(0, flash - realDt * flashDecay);
    }

    public void reset() {
        trauma = 0;
        flash = 0;
    }

    public double shakeX() {
        double s = trauma * trauma * 22;
        return s * Noise.perlin(time * 26, 1.7);
    }

    public double shakeY() {
        double s = trauma * trauma * 22;
        return s * Noise.perlin(5.3, time * 26);
    }

    public void renderFlash(GraphicsContext gc, View v) {
        if (flash <= 0.003) return;
        v.base(gc);
        gc.setGlobalAlpha(Math.min(1, flash));
        gc.setFill(flashColor);
        gc.fillRect(-100, -100, View.W + 200, View.H + 200);
        gc.setGlobalAlpha(1);
    }
}

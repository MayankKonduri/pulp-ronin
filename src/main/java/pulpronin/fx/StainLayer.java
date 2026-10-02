package pulpronin.fx;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import pulpronin.art.FruitSprites;
import pulpronin.art.SplatArt;
import pulpronin.gfx.View;
import pulpronin.util.Rng;

import java.util.ArrayList;

/**
 * Juice stains that soak into the cutting board. Each stain stays vivid for a few seconds and then slowly
 * fades away. The splat image is stretched along the swipe direction because juice is flung that way.
 */
public final class StainLayer {
    private static final int MAX = 160;
    private static final double HALF = SplatArt.SIZE / 2.0;

    private static final class Stain {
        Image img;
        double x, y, rot, sx, sy;
        double age, hold, life, alpha;
    }

    private final ArrayList<Stain> stains = new ArrayList<>();

    /** Large splat where a fruit was cut. */
    public void splat(FruitSprites art, double x, double y, double angle, double radius) {
        double s = radius * 3.0 / HALF;
        add(Rng.pick(art.stains), x, y, angle, s * 1.25, s * 0.9, 2.5, 11 + Rng.range(0, 2), 0.95);
    }

    /** Tiny stain left by a single droplet that landed on the board. */
    public void drop(FruitSprites art, double x, double y, double size) {
        double s = size * 1.4 / (HALF * 0.3);
        add(Rng.pick(art.stains), x, y, Rng.range(0, Math.PI * 2), s, s, 1.5, 7, 0.8);
    }

    /** Soot mark from an explosion. */
    public void scorch(Image img, double x, double y, double radius) {
        double s = radius / HALF;
        add(img, x, y, Rng.range(0, Math.PI * 2), s, s, 4, 14, 1.0);
    }

    private void add(Image img, double x, double y, double rot, double sx, double sy, double hold, double life, double alpha) {
        if (stains.size() >= MAX) stains.remove(0);
        Stain st = new Stain();
        st.img = img;
        st.x = x;
        st.y = y;
        st.rot = rot;
        st.sx = sx;
        st.sy = sy;
        st.hold = hold;
        st.life = life;
        st.alpha = alpha;
        stains.add(st);
    }

    /** Ages all stains in real time (so they fade even during slow motion). */
    public void update(double realDt) {
        for (int i = stains.size() - 1; i >= 0; i--) {
            Stain s = stains.get(i);
            s.age += realDt;
            if (s.age >= s.life) stains.remove(i);
        }
    }

    /** Makes every current stain fade out within the given time (used when a new round starts). */
    public void fadeAll(double seconds) {
        for (Stain s : stains) {
            double remaining = s.life - s.age;
            if (remaining > seconds) {
                s.hold = 0;
                s.alpha *= Math.max(0.05, Math.min(1, alphaOf(s)));
                s.age = 0;
                s.life = seconds;
            }
        }
    }

    private static double alphaOf(Stain s) {
        if (s.age < s.hold) return 1;
        return 1 - (s.age - s.hold) / (s.life - s.hold);
    }

    public void clear() {
        stains.clear();
    }

    public void render(GraphicsContext gc, View v) {
        for (Stain s : stains) {
            double a = s.alpha * Math.max(0, alphaOf(s));
            if (a <= 0.004) continue;
            gc.setGlobalAlpha(a);
            v.local(gc, s.x, s.y, s.rot, s.sx, s.sy);
            gc.drawImage(s.img, -HALF, -HALF, HALF * 2, HALF * 2);
        }
        gc.setGlobalAlpha(1);
    }
}

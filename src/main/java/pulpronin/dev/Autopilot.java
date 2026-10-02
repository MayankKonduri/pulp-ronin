package pulpronin.dev;

import pulpronin.core.World;
import pulpronin.entity.Bomb;
import pulpronin.entity.Fruit;
import pulpronin.gfx.View;
import pulpronin.util.MathUtil;

/**
 * A simple computer player used by the developer capture mode: it picks a fruit near the top of its arc,
 * tries several swipe angles, and chooses the one that cuts the most fruit while staying clear of bombs.
 * It drives the real {@link pulpronin.fx.Blade} exactly like mouse input would.
 */
final class Autopilot {
    private static final double SWIPE_TIME = 0.09;
    private static final double HALF_LEN = 150;

    private final World world;
    private boolean active;
    private double t0, sx, sy, ex, ey;
    private double cooldown;
    boolean enabled;
    boolean hitBombs;

    Autopilot(World world) {
        this.world = world;
    }

    /** Swipes through a specific point (used to "click" menu rings). */
    void swipeThrough(double x, double y, double angle, double now) {
        double c = Math.cos(angle), s = Math.sin(angle);
        sx = x - c * HALF_LEN;
        sy = y - s * HALF_LEN;
        ex = x + c * HALF_LEN;
        ey = y + s * HALF_LEN;
        t0 = now;
        active = true;
        world.blade.press(sx, sy, now);
    }

    void update(double now, double dt) {
        if (active) {
            double p = MathUtil.clamp01((now - t0) / SWIPE_TIME);
            world.blade.drag(sx + (ex - sx) * p, sy + (ey - sy) * p, now);
            if (p >= 1) {
                world.blade.release();
                active = false;
                cooldown = 0.12;
            }
            return;
        }
        if (!enabled) return;
        cooldown -= dt;
        if (cooldown > 0) return;

        if (hitBombs && !world.bombs.isEmpty()) {
            Bomb b = world.bombs.get(0);
            if (b.y < View.H - 80) {
                swipeThrough(b.x + b.vx * 0.04, b.y + b.vy * 0.04, 0.3, now);
            }
            return;
        }
        Fruit best = null;
        double bestScore = -1e9;
        for (Fruit f : world.fruits) {
            if (f.y > View.H - 70 || f.y < 30 || f.x < 40 || f.x > View.W - 40) continue;
            double score = -Math.abs(f.vy) * 0.01 + (f.vy > 0 ? f.y * 0.01 : 0) + (f.kind.powerUp != null ? 5 : 0);
            if (score > bestScore) {
                bestScore = score;
                best = f;
            }
        }
        if (best == null) return;
        double px = best.x + best.vx * SWIPE_TIME * 0.5, py = best.y + best.vy * SWIPE_TIME * 0.5;
        double bestAngle = Double.NaN;
        int bestHits = -1;
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 12;
            double c = Math.cos(a), s = Math.sin(a);
            double ax = px - c * HALF_LEN, ay = py - s * HALF_LEN, bx = px + c * HALF_LEN, by = py + s * HALF_LEN;
            boolean safe = true;
            for (Bomb b : world.bombs) {
                if (MathUtil.distPointSegment(b.x, b.y, ax, ay, bx, by) < Bomb.R + 40) safe = false;
            }
            if (!safe) continue;
            int hits = 0;
            for (Fruit f : world.fruits) {
                if (MathUtil.distPointSegment(f.x, f.y, ax, ay, bx, by) < f.hitRadius()) hits++;
            }
            if (hits > bestHits) {
                bestHits = hits;
                bestAngle = a;
            }
        }
        if (!Double.isNaN(bestAngle)) swipeThrough(px, py, bestAngle, now);
    }
}

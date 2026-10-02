package pulpronin.fx;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import pulpronin.art.FruitSprites;
import pulpronin.art.MiscArt;
import pulpronin.gfx.View;
import pulpronin.util.Rng;

import java.util.ArrayDeque;
import java.util.ArrayList;

/**
 * Pooled particle simulation and rendering for all short-lived effects.
 *
 * <p>Juice droplets are simple ballistic points with air drag; they are drawn as ellipses stretched along
 * their velocity (a cheap motion blur) with a tiny specular dot so they read as liquid. When a droplet comes
 * to rest on the board it may leave a small stain. Mist puffs expand and fade, sparks are velocity-aligned
 * streaks that cool from white to red, and so on.
 */
public final class ParticleSystem {
    private static final int MAX = 1600;
    private static final Color HIGHLIGHT = Color.rgb(255, 255, 255, 0.55);
    private static final Color PETAL_SHADOW = Color.rgb(40, 15, 0, 0.12);
    private static final Color SPARK_HOT = Color.rgb(255, 244, 190);
    private static final Color SPARK_WARM = Color.rgb(255, 170, 50);
    private static final Color SPARK_COOL = Color.rgb(230, 70, 15);

    private final ArrayList<Particle> live = new ArrayList<>();
    private final ArrayDeque<Particle> pool = new ArrayDeque<>();
    private final Particle scratch = new Particle();
    private final MiscArt misc;
    private final StainLayer stains;

    public ParticleSystem(MiscArt misc, StainLayer stains) {
        this.misc = misc;
        this.stains = stains;
    }

    /** Returns a fresh particle that is already registered as alive (or a throwaway one if at capacity). */
    public Particle spawn(int type) {
        if (live.size() >= MAX) {
            scratch.reset();
            return scratch;
        }
        Particle p = pool.isEmpty() ? new Particle() : pool.pop();
        p.reset();
        p.type = type;
        live.add(p);
        return p;
    }

    public int count() {
        return live.size();
    }

    public void clear() {
        pool.addAll(live);
        live.clear();
    }

    // ------------------------------------------------------------------------------------------------
    // Emitters
    // ------------------------------------------------------------------------------------------------

    /** The burst of juice when a fruit is cut: droplets sprayed mostly perpendicular to the cut, plus mist. */
    public void juiceBurst(FruitSprites art, double x, double y, double cutAngle, double bvx, double bvy,
                           double radius, double amount) {
        double cx = Math.cos(cutAngle), cy = Math.sin(cutAngle);
        double nx = -cy, ny = cx;
        double bs = Math.hypot(bvx, bvy);
        double bk = bs > 1 ? Math.min(500, bs * 0.25) / bs : 0;
        int drops = (int) ((20 + radius * 0.55) * amount);
        for (int i = 0; i < drops; i++) {
            Particle p = spawn(Particle.DROPLET);
            double along = Rng.range(-0.85, 0.85) * radius;
            p.x = x + cx * along + Rng.gauss() * 3;
            p.y = y + cy * along + Rng.gauss() * 3;
            double side = Rng.sign();
            double spread = Rng.gauss() * 0.9;
            double dx = nx * side + cx * spread, dy = ny * side + cy * spread;
            double len = Math.hypot(dx, dy);
            double speed = 110 + Math.pow(Rng.next(), 1.6) * 560;
            p.vx = dx / len * speed + bvx * bk * Rng.range(0.4, 1.2);
            p.vy = dy / len * speed + bvy * bk * Rng.range(0.4, 1.2) - Rng.range(40, 160);
            p.size = 1.4 + Math.pow(Rng.next(), 2.2) * 4.6;
            p.life = p.maxLife = Rng.range(0.45, 1.15);
            p.gravity = 1.0;
            p.drag = 0.8;
            p.color = Rng.chance(0.2) ? art.juiceLight : art.juice;
            p.source = art;
        }
        int mists = (int) (6 * amount + 1);
        for (int i = 0; i < mists; i++) {
            Particle p = spawn(Particle.MIST);
            p.x = x + Rng.gauss() * radius * 0.4;
            p.y = y + Rng.gauss() * radius * 0.4;
            p.vx = Rng.gauss() * 60 + bvx * 0.05;
            p.vy = Rng.gauss() * 60 - 30 + bvy * 0.05;
            p.size = radius * Rng.range(0.45, 0.85);
            p.life = p.maxLife = Rng.range(0.4, 0.75);
            p.rot = Rng.range(0, 6.28);
            p.drag = 2.5;
            p.gravity = 0.05;
            p.image = art.mist;
        }
    }

    /** A single drip falling from a cut half. */
    public void drip(FruitSprites art, double x, double y, double vx, double vy) {
        Particle p = spawn(Particle.DROPLET);
        p.x = x;
        p.y = y;
        p.vx = vx * 0.9 + Rng.gauss() * 25;
        p.vy = vy * 0.9 + Rng.gauss() * 25;
        p.size = Rng.range(1.4, 3.2);
        p.life = p.maxLife = Rng.range(0.4, 0.9);
        p.gravity = 1;
        p.drag = 0.6;
        p.color = art.juice;
        p.source = art;
    }

    /** Bright streak along the line of a cut. */
    public void slash(double x, double y, double angle, double length, Color glow) {
        Particle p = spawn(Particle.SLASH);
        p.x = x;
        p.y = y;
        p.rot = angle;
        p.size = length;
        p.life = p.maxLife = 0.2;
        p.color = glow;
    }

    public void sparks(double x, double y, int count, double minSpeed, double maxSpeed, double dir, double spread,
                       double life, double size) {
        for (int i = 0; i < count; i++) {
            Particle p = spawn(Particle.SPARK);
            p.x = x;
            p.y = y;
            double a = dir + Rng.gauss() * spread;
            double sp = Rng.range(minSpeed, maxSpeed);
            p.vx = Math.cos(a) * sp;
            p.vy = Math.sin(a) * sp;
            p.size = size * Rng.range(0.6, 1.3);
            p.life = p.maxLife = life * Rng.range(0.5, 1.2);
            p.gravity = 0.45;
            p.drag = 1.6;
        }
    }

    public void smoke(double x, double y, int count, double spread, double size) {
        for (int i = 0; i < count; i++) {
            Particle p = spawn(Particle.SMOKE);
            double a = Rng.range(0, Math.PI * 2), d = Rng.next() * spread;
            p.x = x + Math.cos(a) * d * 0.3;
            p.y = y + Math.sin(a) * d * 0.3;
            p.vx = Math.cos(a) * d * Rng.range(1.5, 3.5);
            p.vy = Math.sin(a) * d * Rng.range(1.5, 3.5) - 40;
            p.size = size * Rng.range(0.6, 1.2);
            p.rot = Rng.range(0, 6.28);
            p.spin = Rng.gauss();
            p.life = p.maxLife = Rng.range(1.0, 2.2);
            p.drag = 1.8;
            p.gravity = -0.05;
            p.image = misc.smoke;
        }
    }

    public void shards(double x, double y, int count, Color color, double speed, double size) {
        for (int i = 0; i < count; i++) {
            Particle p = spawn(Particle.SHARD);
            double a = Rng.range(0, Math.PI * 2);
            double sp = speed * Rng.range(0.4, 1.2);
            p.x = x;
            p.y = y;
            p.vx = Math.cos(a) * sp;
            p.vy = Math.sin(a) * sp - speed * 0.3;
            p.size = size * Rng.range(0.5, 1.3);
            p.rot = Rng.range(0, 6.28);
            p.spin = Rng.gauss() * 12;
            p.life = p.maxLife = Rng.range(0.7, 1.4);
            p.gravity = 1;
            p.drag = 0.4;
            p.color = color;
        }
    }

    /** Twinkling four-pointed stars (power-ups, high scores). */
    public void stars(double x, double y, int count, Color color, double radius) {
        for (int i = 0; i < count; i++) {
            Particle p = spawn(Particle.STAR);
            double a = Rng.range(0, Math.PI * 2), d = Math.sqrt(Rng.next()) * radius;
            p.x = x + Math.cos(a) * d;
            p.y = y + Math.sin(a) * d;
            p.vx = Math.cos(a) * Rng.range(20, 90);
            p.vy = Math.sin(a) * Rng.range(20, 90) - 30;
            p.size = Rng.range(5, 13);
            p.rot = Rng.range(0, 0.8);
            p.spin = Rng.gauss() * 2;
            p.life = p.maxLife = Rng.range(0.5, 1.1);
            p.drag = 1.5;
            p.color = color;
        }
    }

    public void ring(double x, double y, double radius, Color color, double life) {
        Particle p = spawn(Particle.RING);
        p.x = x;
        p.y = y;
        p.size = radius;
        p.life = p.maxLife = life;
        p.color = color;
    }

    /** A cherry-blossom petal drifting down from above the board. */
    public void petal(double x, double y) {
        Particle p = spawn(Particle.PETAL);
        p.x = x;
        p.y = y;
        p.vx = Rng.range(20, 70);
        p.vy = Rng.range(25, 55);
        p.size = Rng.range(0.55, 1.0);
        p.rot = Rng.range(0, 6.28);
        p.spin = Rng.gauss() * 1.5;
        p.phase = Rng.range(0, 6.28);
        p.life = p.maxLife = 30;
        p.image = Rng.pick(misc.petals);
    }

    // ------------------------------------------------------------------------------------------------
    // Simulation
    // ------------------------------------------------------------------------------------------------

    public void update(double dt, double gravity) {
        for (int i = live.size() - 1; i >= 0; i--) {
            Particle p = live.get(i);
            p.life -= dt;
            boolean offscreen = p.y > View.H + 90 || p.x < -140 || p.x > View.W + 140 || p.y < -400;
            if (p.life <= 0 || offscreen) {
                if (p.type == Particle.DROPLET && !offscreen && p.source != null && p.size > 2.0 && Rng.chance(0.35)) {
                    stains.drop(p.source, p.x, p.y, p.size);
                }
                live.set(i, live.get(live.size() - 1));
                live.remove(live.size() - 1);
                pool.push(p);
                continue;
            }
            double damp = Math.max(0, 1 - p.drag * dt);
            p.vx *= damp;
            p.vy *= damp;
            p.vy += gravity * p.gravity * dt;
            if (p.type == Particle.PETAL) {
                p.phase += dt * 2.6;
                p.vx += Math.sin(p.phase * 0.7) * 22 * dt;
                p.vy = Math.min(p.vy, 70);
            }
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.rot += p.spin * dt;
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------------------------------------

    /** Petals float just above the board, below the flying fruit. */
    public void renderPetals(GraphicsContext gc, View v) {
        for (Particle p : live) {
            if (p.type != Particle.PETAL) continue;
            double flip = Math.max(0.2, Math.abs(Math.cos(p.phase)));
            v.local(gc, p.x + 5, p.y + 9, p.rot, p.size * flip, p.size);
            gc.setFill(PETAL_SHADOW);
            gc.fillOval(-7, -5, 14, 10);
            v.local(gc, p.x, p.y, p.rot, p.size * flip, p.size);
            gc.drawImage(p.image, -16, -12, 32, 24);
        }
    }

    public void render(GraphicsContext gc, View v) {
        // Soft layers first, then crisp ones.
        for (Particle p : live) {
            if (p.type == Particle.SMOKE) drawImageParticle(gc, v, p, p.remaining() * 0.75, 1.9);
        }
        for (Particle p : live) {
            if (p.type == Particle.MIST) drawImageParticle(gc, v, p, p.remaining() * 0.8, 1.6);
        }
        for (Particle p : live) {
            switch (p.type) {
                case Particle.DROPLET: drawDroplet(gc, v, p); break;
                case Particle.SHARD: drawShard(gc, v, p); break;
                default: break;
            }
        }
        for (Particle p : live) {
            switch (p.type) {
                case Particle.SPARK: drawSpark(gc, v, p); break;
                case Particle.STAR: drawStar(gc, v, p); break;
                case Particle.SLASH: drawSlash(gc, v, p); break;
                case Particle.RING: drawRing(gc, v, p); break;
                default: break;
            }
        }
        gc.setGlobalAlpha(1);
    }

    private void drawImageParticle(GraphicsContext gc, View v, Particle p, double alpha, double grow) {
        double s = p.size * (1 + grow * (1 - p.remaining()));
        gc.setGlobalAlpha(Math.min(1, alpha));
        v.local(gc, p.x, p.y, p.rot);
        Image img = p.image;
        gc.drawImage(img, -s, -s, s * 2, s * 2);
    }

    private void drawDroplet(GraphicsContext gc, View v, Particle p) {
        double a = Math.min(1, p.life / 0.15);
        double speed = Math.hypot(p.vx, p.vy);
        double len = p.size * (1 + Math.min(3, speed * 0.004));
        v.local(gc, p.x, p.y, Math.atan2(p.vy, p.vx));
        gc.setGlobalAlpha(a * 0.92);
        gc.setFill(p.color);
        gc.fillOval(-len, -p.size, len * 2, p.size * 2);
        if (p.size > 1.8) {
            gc.setFill(HIGHLIGHT);
            gc.fillOval(len * 0.05, -p.size * 0.6, len * 0.55, p.size * 0.5);
        }
    }

    private void drawShard(GraphicsContext gc, View v, Particle p) {
        v.local(gc, p.x, p.y, p.rot);
        gc.setGlobalAlpha(Math.min(1, p.remaining() * 2));
        gc.setFill(p.color);
        double s = p.size;
        gc.fillPolygon(new double[]{-s, s * 0.8, s * 0.1}, new double[]{-s * 0.5, -s * 0.3, s * 0.7}, 3);
    }

    private void drawSpark(GraphicsContext gc, View v, Particle p) {
        double r = p.remaining();
        Color c = r > 0.6 ? SPARK_HOT : (r > 0.3 ? SPARK_WARM : SPARK_COOL);
        v.base(gc);
        gc.setGlobalAlpha(Math.min(1, r * 1.6));
        gc.setStroke(c);
        gc.setLineWidth(p.size);
        gc.strokeLine(p.x, p.y, p.x - p.vx * 0.028, p.y - p.vy * 0.028);
    }

    private void drawStar(GraphicsContext gc, View v, Particle p) {
        double r = p.remaining();
        double s = p.size * Math.sin(Math.PI * r);
        if (s < 0.3) return;
        v.local(gc, p.x, p.y, p.rot);
        gc.setGlobalAlpha(Math.min(1, r * 1.5));
        gc.setFill(p.color);
        double w = s * 0.18;
        gc.fillPolygon(new double[]{-s, 0, s, 0}, new double[]{0, -w, 0, w}, 4);
        gc.fillPolygon(new double[]{0, w, 0, -w}, new double[]{-s, 0, s, 0}, 4);
        gc.setFill(Color.WHITE);
        gc.fillOval(-w * 1.2, -w * 1.2, w * 2.4, w * 2.4);
    }

    private void drawSlash(GraphicsContext gc, View v, Particle p) {
        double r = p.remaining();
        double len = p.size * (0.7 + 0.3 * (1 - r));
        v.local(gc, p.x, p.y, p.rot);
        gc.setGlobalAlpha(r * 0.45);
        gc.setFill(p.color);
        double w = 8 * r + 2;
        gc.fillPolygon(new double[]{-len / 2, 0, len / 2, 0}, new double[]{0, -w, 0, w}, 4);
        gc.setGlobalAlpha(r);
        gc.setFill(Color.WHITE);
        double w2 = 2.2 * r + 0.4;
        gc.fillPolygon(new double[]{-len / 2, 0, len / 2, 0}, new double[]{0, -w2, 0, w2}, 4);
    }

    private void drawRing(GraphicsContext gc, View v, Particle p) {
        double r = p.remaining();
        double rad = p.size * Math.pow(1 - r, 0.55);
        v.base(gc);
        gc.setGlobalAlpha(r * 0.8);
        gc.setStroke(p.color);
        gc.setLineWidth(14 * r + 1);
        gc.strokeOval(p.x - rad, p.y - rad, rad * 2, rad * 2);
    }
}

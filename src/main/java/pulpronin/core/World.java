package pulpronin.core;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import pulpronin.art.FruitKind;
import pulpronin.art.FruitSprites;
import pulpronin.art.WoodBoard;
import pulpronin.entity.Bomb;
import pulpronin.entity.Fruit;
import pulpronin.entity.FruitHalf;
import pulpronin.fx.Blade;
import pulpronin.fx.Camera;
import pulpronin.fx.ParticleSystem;
import pulpronin.fx.Popups;
import pulpronin.fx.StainLayer;
import pulpronin.fx.TimeWarp;
import pulpronin.gfx.Noise;
import pulpronin.gfx.View;
import pulpronin.util.MathUtil;
import pulpronin.util.Rng;

import java.util.ArrayList;
import java.util.List;

/**
 * The physical play-field: everything that flies, splashes and stains, plus the blade that cuts it.
 *
 * <p>The world knows nothing about scores or menus; it simulates and draws, and reports gameplay events
 * (fruit sliced, bomb hit, fruit dropped) to a {@link Listener}. The same world is reused by the menu and
 * game-over screens so their fruit can be sliced with full effects too.
 */
public final class World {
    /** Gameplay events raised by the world. */
    public interface Listener {
        void fruitSliced(Fruit fruit, double angle);

        void bombSliced(Bomb bomb);

        void fruitMissed(Fruit fruit);
    }

    public static final double BASE_GRAVITY = 980;
    private static final double DETONATE_DELAY = 0.85;

    public final Assets assets;
    public final List<Fruit> fruits = new ArrayList<>();
    public final List<FruitHalf> halves = new ArrayList<>();
    public final List<Bomb> bombs = new ArrayList<>();
    public final StainLayer stains = new StainLayer();
    public final ParticleSystem particles;
    public final Popups popups = new Popups();
    public final Blade blade = new Blade();
    public final Camera camera = new Camera();
    public final TimeWarp time = new TimeWarp();

    public double gravity = BASE_GRAVITY;
    public Listener listener;
    /** Accumulated (scaled) game time and unscaled real time. */
    public double gameClock, realClock;
    /** Petals spawned per second. */
    public double petalRate = 0.6;
    public boolean frozen;

    private double petalAccum;
    private Bomb detonating;
    private double detonateTimer;
    private double lastDt;

    public World(Assets assets) {
        this.assets = assets;
        this.particles = new ParticleSystem(assets.misc, stains);
    }

    // ------------------------------------------------------------------------------------------------
    // Spawning
    // ------------------------------------------------------------------------------------------------

    public Fruit launchFruit(FruitKind kind, double x, double y, double vx, double vy) {
        Fruit f = new Fruit(kind, assets.sprites(kind));
        f.x = x;
        f.y = y;
        f.vx = vx;
        f.vy = vy;
        f.rot = Rng.range(0, MathUtil.TAU);
        f.spin = Rng.sign() * Rng.range(0.6, 3.2);
        fruits.add(f);
        return f;
    }

    public Bomb launchBomb(double x, double y, double vx, double vy) {
        Bomb b = new Bomb();
        b.x = x;
        b.y = y;
        b.vx = vx;
        b.vy = vy;
        b.rot = Rng.range(-0.5, 0.5);
        b.spin = Rng.sign() * Rng.range(0.3, 1.2);
        bombs.add(b);
        return b;
    }

    // ------------------------------------------------------------------------------------------------
    // Slicing
    // ------------------------------------------------------------------------------------------------

    /**
     * Tests all blade segments recorded since the last frame against fruit and bombs. A fruit is cut when a
     * fast-enough segment passes within its radius; the cut follows that segment's direction.
     */
    public void processBlade(boolean canSlice) {
        List<Blade.Segment> segs = blade.segments();
        if (canSlice && !frozen) {
            for (Blade.Segment s : segs) {
                if (s.speed < Blade.CUT_SPEED) continue;
                double segLen = Math.hypot(s.x1 - s.x0, s.y1 - s.y0);
                double angle = segLen > 6 ? Math.atan2(s.y1 - s.y0, s.x1 - s.x0) : blade.cutAngle();
                for (int i = fruits.size() - 1; i >= 0; i--) {
                    Fruit f = fruits.get(i);
                    if (MathUtil.distPointSegment(f.x, f.y, s.x0, s.y0, s.x1, s.y1) < f.hitRadius()) {
                        fruits.remove(i);
                        cut(f, angle);
                        if (listener != null) listener.fruitSliced(f, angle);
                    }
                }
                for (int i = bombs.size() - 1; i >= 0; i--) {
                    Bomb b = bombs.get(i);
                    if (b != detonating && MathUtil.distPointSegment(b.x, b.y, s.x0, s.y0, s.x1, s.y1) < b.hitRadius()) {
                        if (listener != null) listener.bombSliced(b);
                    }
                }
            }
        }
        blade.clearSegments();
    }

    /** Splits a fruit into halves with juice, a slash flash and a stain. Scoring is the listener's job. */
    public void cut(Fruit f, double angle) {
        FruitHalf[] hs = FruitHalf.split(f, angle, blade.velX(), blade.velY());
        halves.add(hs[0]);
        halves.add(hs[1]);
        FruitSprites art = f.art;
        double r = f.kind.maxRadius();
        particles.juiceBurst(art, f.x, f.y, angle, blade.velX(), blade.velY(), r, 1.0);
        particles.slash(f.x, f.y, angle, r * 2.8, art.juiceLight);
        stains.splat(art, f.x, f.y, angle, r);
        camera.addTrauma(0.08);
        assets.audio.slice(f.x, r);
        if (f.kind.powerUp != null) {
            particles.stars(f.x, f.y, 18, f.kind.powerUp.color, r);
            particles.ring(f.x, f.y, r * 3.2, f.kind.powerUp.color, 0.5);
        }
    }

    /** Starts the bomb detonation sequence: time nearly freezes, light rays burst out, then it explodes. */
    public void detonate(Bomb b) {
        if (detonating != null) return;
        detonating = b;
        detonateTimer = 0;
        time.drama(0.04, DETONATE_DELAY + 0.05);
        camera.addTrauma(0.35);
        assets.audio.tension();
    }

    public boolean isDetonating() {
        return detonating != null;
    }

    private void explode(Bomb b) {
        bombs.remove(b);
        detonating = null;
        camera.addTrauma(1.0);
        camera.flash(1.0, Color.WHITE, 0.9);
        particles.sparks(b.x, b.y, 90, 300, 1100, 0, Math.PI, 1.0, 2.6);
        particles.smoke(b.x, b.y, 26, 120, 60);
        particles.shards(b.x, b.y, 18, Color.web("#2a2c31"), 700, 7);
        particles.ring(b.x, b.y, 420, Color.web("#ffd28a"), 0.6);
        particles.ring(b.x, b.y, 260, Color.web("#ffffff"), 0.35);
        stains.scorch(assets.scorch, b.x, b.y, 150);
        assets.audio.explosion(b.x);
        // The blast throws everything on screen away from the bomb.
        for (Fruit f : fruits) blast(f, b.x, b.y);
        for (FruitHalf h : halves) blast(h, b.x, b.y);
        for (Bomb o : bombs) blast(o, b.x, b.y);
    }

    private static void blast(pulpronin.entity.Body o, double bx, double by) {
        double dx = o.x - bx, dy = o.y - by;
        double d = Math.max(30, Math.hypot(dx, dy));
        double k = 900 * Math.min(1, 260 / d);
        o.vx += dx / d * k;
        o.vy += dy / d * k - 200;
        o.spin += Rng.gauss() * 8;
    }

    // ------------------------------------------------------------------------------------------------
    // Simulation
    // ------------------------------------------------------------------------------------------------

    public void update(double realDt) {
        time.update(realDt);
        camera.update(realDt);
        double dt = frozen ? 0 : realDt * time.scale();
        lastDt = dt;
        gameClock += dt;
        realClock += realDt;

        for (int i = fruits.size() - 1; i >= 0; i--) {
            Fruit f = fruits.get(i);
            f.step(dt, gravity);
            f.age += dt;
            double r = f.kind.maxRadius();
            if (!f.entered && f.y < View.H - r * 0.6) f.entered = true;
            boolean gone = f.vy > 0 && f.y > View.H + r + 30;
            if (gone || f.y > View.H + 600 || f.x < -400 || f.x > View.W + 400) {
                fruits.remove(i);
                if (gone && f.entered && !f.noPenalty && listener != null) listener.fruitMissed(f);
            }
        }
        for (int i = bombs.size() - 1; i >= 0; i--) {
            Bomb b = bombs.get(i);
            if (b != detonating) b.step(dt, gravity);
            b.age += dt;
            b.sparkTimer -= dt;
            if (b.sparkTimer <= 0) {
                b.sparkTimer = 0.03;
                double tx = b.fuseTipX(assets.bomb), ty = b.fuseTipY(assets.bomb);
                particles.sparks(tx, ty, 2, 60, 200, -Math.PI / 2 + b.rot, 1.1, 0.35, 1.3);
            }
            if (b.vy > 0 && b.y > View.H + Bomb.R + 40 || b.y > View.H + 600) bombs.remove(i);
        }
        for (int i = halves.size() - 1; i >= 0; i--) {
            FruitHalf h = halves.get(i);
            h.step(dt, gravity);
            h.dripTimer -= dt;
            if (h.age < 1.0 && h.dripTimer <= 0 && h.faceVisible()) {
                h.dripTimer = Rng.range(0.04, 0.11);
                double lx = Rng.range(-0.8, 0.8) * h.faceRadius();
                particles.drip(h.art, h.worldX(lx, 0), h.worldY(lx, 0), h.vx, h.vy);
            }
            if (h.y > View.H + 200 || h.x < -300 || h.x > View.W + 300) halves.remove(i);
        }

        if (detonating != null) {
            detonateTimer += realDt;
            if (detonateTimer >= DETONATE_DELAY) explode(detonating);
        }

        petalAccum += realDt * petalRate;
        while (petalAccum >= 1) {
            petalAccum -= 1;
            particles.petal(Rng.range(-160, View.W - 100), Rng.range(-60, -20));
        }

        particles.update(dt, gravity);
        stains.update(realDt);
        popups.update(realDt);
        blade.update(nowSeconds());
        assets.audio.fuse(!bombs.isEmpty() && !frozen, bombs.size());
    }

    public double lastGameDt() {
        return lastDt;
    }

    /** Removes everything that flies (used between rounds); stains fade out gracefully instead. */
    public void clearAll() {
        fruits.clear();
        halves.clear();
        bombs.clear();
        detonating = null;
        particles.clear();
        popups.clear();
        stains.fadeAll(1.5);
        time.reset();
        assets.audio.fuse(false, 0);
    }

    // ------------------------------------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------------------------------------

    public void renderBackground(GraphicsContext gc, View v) {
        v.base(gc);
        double m = WoodBoard.MARGIN;
        gc.drawImage(assets.board, -m, -m, View.W + 2 * m, View.H + 2 * m);
        // Lantern flicker: a barely perceptible breathing of the warm light pool.
        double flicker = 0.05 + 0.035 * Noise.perlin(realClock * 1.7, 0.3) + 0.015 * Noise.perlin(realClock * 7, 2);
        gc.setFill(new RadialGradient(0, 0, View.W / 2, -60, 760, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 190, 110, Math.max(0, flicker))), new Stop(1, Color.rgb(255, 160, 80, 0))));
        gc.fillRect(-m, -m, View.W + 2 * m, View.H + 2 * m);
        stains.render(gc, v);
        particles.renderPetals(gc, v);
    }

    public void renderObjects(GraphicsContext gc, View v) {
        for (FruitHalf h : halves) h.drawShadow(gc, v);
        for (Fruit f : fruits) f.drawShadow(gc, v);
        for (Bomb b : bombs) b.drawShadow(gc, v);
        for (FruitHalf h : halves) h.draw(gc, v);
        for (Fruit f : fruits) f.draw(gc, v, realClock);
        for (Bomb b : bombs) b.draw(gc, v, assets.bomb, realClock);
        if (detonating != null) renderDetonation(gc, v);
        particles.render(gc, v);
    }

    /** Light rays bursting out of a bomb in the moment before it explodes. */
    private void renderDetonation(GraphicsContext gc, View v) {
        Bomb b = detonating;
        double t = MathUtil.clamp01(detonateTimer / DETONATE_DELAY);
        v.local(gc, b.x, b.y, realClock * 0.6);
        int rays = 16;
        double len = 140 + 1300 * t * t;
        for (int i = 0; i < rays; i++) {
            double a = i * MathUtil.TAU / rays + (i % 2) * 0.1;
            double w = 0.05 + 0.04 * Math.sin(i * 7.3 + realClock * 10);
            gc.setFill(i % 2 == 0 ? Color.rgb(255, 245, 210, 0.25 + 0.5 * t) : Color.rgb(255, 160, 60, 0.2 + 0.4 * t));
            gc.fillPolygon(new double[]{0, Math.cos(a - w) * len, Math.cos(a + w) * len},
                    new double[]{0, Math.sin(a - w) * len, Math.sin(a + w) * len}, 3);
        }
        double g = 60 + 120 * t;
        gc.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 255, 255, 0.9)), new Stop(0.4, Color.rgb(255, 230, 160, 0.6 * t + 0.2)),
                new Stop(1, Color.rgb(255, 120, 40, 0))));
        gc.fillOval(-g, -g, g * 2, g * 2);
    }

    public void renderOverlay(GraphicsContext gc, View v, Color bladeGlow) {
        blade.render(gc, v, nowSeconds(), bladeGlow);
        popups.render(gc, v);
    }

    /** Source of wall-clock time; replaceable so the developer capture mode can run on simulated time. */
    public static java.util.function.DoubleSupplier clock = () -> System.nanoTime() / 1e9;

    /** Wall-clock seconds; mouse events are stamped with the same clock so blade speeds are accurate. */
    public static double nowSeconds() {
        return clock.getAsDouble();
    }
}

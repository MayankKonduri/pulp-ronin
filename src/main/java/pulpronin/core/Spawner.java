package pulpronin.core;

import pulpronin.art.FruitKind;
import pulpronin.entity.Fruit;
import pulpronin.entity.PowerUp;
import pulpronin.gfx.View;
import pulpronin.util.MathUtil;
import pulpronin.util.Rng;

import java.util.ArrayList;
import java.util.List;

/**
 * Decides what to throw and when. Fruit arrives in "waves" built from a handful of patterns (a volley, a
 * sweeping stream, a fountain, a crossfire). A difficulty value rising from 0 to 1 over the first few minutes
 * shrinks the pauses between waves, makes waves bigger, mixes in more bombs and speeds everything up.
 *
 * <p>Every throw is aimed: given where it starts, how high it should peak and where it should come back down,
 * the launch velocity is solved from the ballistic equations so fruit always arcs nicely through the screen.
 */
public final class Spawner {
    /** Notified when the Classic difficulty stage increases. */
    public interface StageListener {
        void stageChanged(int stage);
    }

    private static final class Launch {
        double at;
        FruitKind kind;   // null = bomb
        double x0, apexY, landX;
    }

    private static final List<FruitKind> REGULAR = FruitKind.regular();

    private final World world;
    private final GameMode mode;
    private final ArrayList<Launch> queue = new ArrayList<>();
    private double t;
    private double waveTimer = 0.7;
    private int stage = 1;
    private double frenzyTimer, frenzyEmit;
    private boolean frenzyLeft;
    /** The game turns this off while a power-up is active or one is already on screen. */
    public boolean allowPowerUps = true;
    public StageListener stageListener;

    public Spawner(World world, GameMode mode) {
        this.world = world;
        this.mode = mode;
    }

    /** Difficulty from 0 (start) to 1 (full intensity). */
    public double difficulty() {
        return mode == GameMode.ZEN ? MathUtil.clamp01(t / GameMode.ZEN_SECONDS) : MathUtil.clamp01(t / 170);
    }

    public int stage() {
        return stage;
    }

    public void startFrenzy(double seconds) {
        frenzyTimer = seconds;
        frenzyEmit = 0;
    }

    public boolean frenzyActive() {
        return frenzyTimer > 0;
    }

    public void update(double dt) {
        t += dt;
        double d = difficulty();
        double speed = 1 + 0.2 * d;
        world.gravity = World.BASE_GRAVITY * speed * speed;

        if (mode == GameMode.CLASSIC) {
            int s = Math.min(9, 1 + (int) (t / 30));
            if (s != stage) {
                stage = s;
                if (stageListener != null) stageListener.stageChanged(stage);
            }
        }

        for (int i = queue.size() - 1; i >= 0; i--) {
            Launch l = queue.get(i);
            l.at -= dt;
            if (l.at <= 0) {
                queue.remove(i);
                fire(l);
            }
        }

        if (frenzyTimer > 0) {
            frenzyTimer -= dt;
            frenzyEmit -= dt;
            if (frenzyEmit <= 0) {
                frenzyEmit = Rng.range(0.1, 0.17);
                frenzyThrow();
            }
            return;
        }

        waveTimer -= dt;
        int airborne = world.fruits.size() + world.bombs.size();
        int maxAirborne = 3 + (int) (d * 7);
        if (waveTimer <= 0 && queue.isEmpty() && airborne <= maxAirborne) {
            double duration = spawnWave(d);
            double gap = (mode == GameMode.ZEN ? MathUtil.lerp(1.1, 0.5, d) : MathUtil.lerp(1.6, 0.6, d));
            waveTimer = duration + gap * Rng.range(0.85, 1.15);
        }
    }

    /** Builds one wave and returns how long it takes to launch completely. */
    private double spawnWave(double d) {
        int count = MathUtil.clamp((int) Math.round(1 + d * 4 + Rng.next() * (1 + d * 2)), 1, 7);
        if (t < 2) count = 2;
        if (mode == GameMode.ZEN) count = Math.max(2, count);
        List<Launch> wave = new ArrayList<>();
        double r = Rng.next();
        if (count == 1) {
            single(wave);
        } else if (r < 0.34) {
            volley(wave, count);
        } else if (r < 0.6) {
            stream(wave, count);
        } else if (r < 0.8) {
            fountain(wave, count);
        } else {
            crossfire(wave, count);
        }

        if (mode == GameMode.CLASSIC && t > 7) {
            double p = 0.18 + 0.35 * d;
            if (Rng.chance(p)) {
                int bombs = 1 + (d > 0.5 && Rng.chance(0.35) ? 1 : 0) + (d > 0.85 && Rng.chance(0.25) ? 1 : 0);
                for (int i = 0; i < bombs; i++) {
                    Launch b = new Launch();
                    Launch ref = wave.get(Rng.range(0, wave.size() - 1));
                    b.at = ref.at + Rng.range(0.0, 0.25);
                    b.x0 = MathUtil.clamp(ref.x0 + Rng.range(-180, 180), 90, View.W - 90);
                    b.apexY = Rng.range(0.14, 0.42) * View.H;
                    b.landX = MathUtil.clamp(b.x0 + Rng.range(-200, 200), 80, View.W - 80);
                    wave.add(b);
                }
            }
        }
        double powerChance = mode == GameMode.ZEN ? 0.08 : 0.06;
        if (allowPowerUps && t > 12 && Rng.chance(powerChance) && noPowerUpOnScreen()) {
            for (Launch l : wave) {
                if (l.kind != null) {
                    PowerUp p = Rng.pick(PowerUp.values());
                    l.kind = FruitKind.forPowerUp(p);
                    break;
                }
            }
        }
        double duration = 0;
        for (Launch l : wave) duration = Math.max(duration, l.at);
        queue.addAll(wave);
        return duration;
    }

    private boolean noPowerUpOnScreen() {
        for (Fruit f : world.fruits) if (f.kind.powerUp != null) return false;
        return true;
    }

    private static FruitKind randomFruit() {
        return Rng.pick(REGULAR);
    }

    private static Launch fruit(double at, double x0, double apexFrac, double landX) {
        Launch l = new Launch();
        l.at = at;
        l.kind = randomFruit();
        l.x0 = x0;
        l.apexY = apexFrac * View.H;
        l.landX = MathUtil.clamp(landX, 70, View.W - 70);
        return l;
    }

    private void single(List<Launch> wave) {
        double x0 = Rng.range(0.25, 0.75) * View.W;
        wave.add(fruit(0, x0, Rng.range(0.15, 0.35), x0 + Rng.range(-220, 220)));
    }

    private void volley(List<Launch> wave, int n) {
        for (int i = 0; i < n; i++) {
            double x0 = Rng.range(0.15, 0.85) * View.W;
            wave.add(fruit(Rng.range(0, 0.1), x0, Rng.range(0.12, 0.42), x0 + Rng.range(-260, 260)));
        }
    }

    private void stream(List<Launch> wave, int n) {
        boolean leftToRight = Rng.chance(0.5);
        double gap = Rng.range(0.15, 0.25);
        for (int i = 0; i < n; i++) {
            double f = n == 1 ? 0.5 : i / (double) (n - 1);
            double x0 = (leftToRight ? MathUtil.lerp(0.12, 0.8, f) : MathUtil.lerp(0.88, 0.2, f)) * View.W;
            double dir = leftToRight ? 1 : -1;
            wave.add(fruit(i * gap, x0, Rng.range(0.16, 0.32), x0 + dir * Rng.range(90, 230)));
        }
    }

    private void fountain(List<Launch> wave, int n) {
        double cx = View.W / 2 + Rng.range(-120, 120);
        double spread = Rng.range(110, 160);
        for (int i = 0; i < n; i++) {
            double land = cx + (i - (n - 1) / 2.0) * spread;
            wave.add(fruit(i * 0.045, cx + Rng.range(-40, 40), Rng.range(0.1, 0.24), land));
        }
    }

    private void crossfire(List<Launch> wave, int n) {
        for (int i = 0; i < n; i++) {
            boolean left = i % 2 == 0;
            double x0 = (left ? Rng.range(0.06, 0.22) : Rng.range(0.78, 0.94)) * View.W;
            double land = (left ? Rng.range(0.6, 0.92) : Rng.range(0.08, 0.4)) * View.W;
            wave.add(fruit(i * 0.22, x0, Rng.range(0.15, 0.36), land));
        }
    }

    /** Solves the launch velocity for an arc that peaks at apexY and returns to the bottom at landX. */
    private void fire(Launch l) {
        double r = l.kind == null ? 40 : l.kind.maxRadius();
        double g = world.gravity;
        double y0 = View.H + r + 20;
        double h = y0 - l.apexY;
        double vy = -Math.sqrt(2 * g * h);
        double total = 2 * Math.sqrt(2 * h / g);
        double vx = (l.landX - l.x0) / total;
        if (l.kind == null) {
            world.launchBomb(l.x0, y0, vx, vy);
            world.assets.audio.bombToss(l.x0);
        } else {
            world.launchFruit(l.kind, l.x0, y0, vx, vy);
            world.assets.audio.launch(l.x0);
        }
    }

    /** Frenzy: fruit hurled in from the sides; these never cost a life. */
    private void frenzyThrow() {
        frenzyLeft = !frenzyLeft;
        FruitKind k = randomFruit();
        double x0 = frenzyLeft ? -50 : View.W + 50;
        double y0 = Rng.range(0.4, 0.8) * View.H;
        double vx = (frenzyLeft ? 1 : -1) * Rng.range(380, 640);
        double vy = -Rng.range(380, 720);
        Fruit f = world.launchFruit(k, x0, y0, vx, vy);
        f.noPenalty = true;
        f.entered = true;
    }
}

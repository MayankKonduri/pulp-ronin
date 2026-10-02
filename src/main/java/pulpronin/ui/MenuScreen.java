package pulpronin.ui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import pulpronin.art.FruitKind;
import pulpronin.core.GameMode;
import pulpronin.core.HighScores;
import pulpronin.core.World;
import pulpronin.entity.Fruit;
import pulpronin.gfx.Fonts;
import pulpronin.gfx.TextFx;
import pulpronin.gfx.View;
import pulpronin.util.MathUtil;
import pulpronin.util.Rng;

import java.util.List;

/**
 * Animated title screen. Modes are chosen by slicing the fruit inside a ring (a watermelon for Classic, a kiwi
 * for Zen, and a bomb to quit). Petals drift across the board, koto music plays, and decorative fruit is tossed
 * up now and then so there is always something to practise on.
 */
public final class MenuScreen {
    /** What the menu can ask the game to do. */
    public interface Actions {
        void play(GameMode mode);

        void quit();
    }

    private static final Color HINT = Color.web("#f3dcc0");
    private static final Color OUTLINE = Color.rgb(30, 10, 2);
    private static final List<FruitKind> TOSS = FruitKind.regular();

    private final World world;
    private final HighScores scores;
    private final Actions actions;
    private final TitleArt title = new TitleArt(View.W / 2, 158);
    private final SliceRing classic, zen, exit;
    private double t;
    private double tossTimer;
    private Runnable pending;
    private double pendingDelay;

    public MenuScreen(World world, HighScores scores, Actions actions) {
        this.world = world;
        this.scores = scores;
        this.actions = actions;
        classic = new SliceRing(world, FruitKind.WATERMELON, "CLASSIC", View.W / 2 - 215, 478, 108);
        zen = new SliceRing(world, FruitKind.ORANGE, "ZEN MODE", View.W / 2 + 215, 478, 108);
        exit = new SliceRing(world, null, "QUIT", View.W - 92, View.H - 96, 66);
        title.setOnSlash(() -> world.assets.audio.swoosh(View.W / 2, 3000));
    }

    public void enter() {
        t = 0;
        tossTimer = 2.5;
        pending = null;
        title.reset();
        classic.reset(1.0);
        zen.reset(1.15);
        exit.reset(1.3);
        classic.sub = "BEST  " + scores.best(GameMode.CLASSIC);
        zen.sub = "BEST  " + scores.best(GameMode.ZEN);
        world.petalRate = 1.1;
    }

    public void update(double dt) {
        t += dt;
        title.update(dt);
        classic.update(dt);
        zen.update(dt);
        exit.update(dt);
        world.assets.audio.ambient(dt);
        if (pending != null) {
            pendingDelay -= dt;
            if (pendingDelay <= 0) {
                Runnable r = pending;
                pending = null;
                r.run();
            }
            return;
        }
        tossTimer -= dt;
        if (tossTimer <= 0 && t > 2) {
            tossTimer = Rng.range(2.2, 4.2);
            tossDecor();
        }
    }

    /** Throws a fruit up from a bottom corner purely for fun (it never costs anything). */
    private void tossDecor() {
        boolean left = Rng.chance(0.5);
        double x0 = left ? Rng.range(40, 260) : Rng.range(View.W - 260, View.W - 40);
        double apex = Rng.range(0.3, 0.5) * View.H;
        double g = world.gravity, y0 = View.H + 60, h = y0 - apex;
        double vy = -Math.sqrt(2 * g * h);
        double vx = (left ? 1 : -1) * Rng.range(60, 160);
        Fruit f = world.launchFruit(Rng.pick(TOSS), x0, y0, vx, vy);
        f.noPenalty = true;
    }

    /** Checks the blade against the option rings; call before the world consumes the blade segments. */
    public void testBlade() {
        if (pending != null) return;
        var segs = world.blade.segments();
        if (classic.test(segs)) choose(classic, () -> actions.play(GameMode.CLASSIC));
        else if (zen.test(segs)) choose(zen, () -> actions.play(GameMode.ZEN));
        else if (exit.test(segs)) choose(exit, actions::quit);
    }

    private void choose(SliceRing ring, Runnable action) {
        ring.slice();
        world.assets.audio.menuSelect();
        pending = action;
        pendingDelay = ring == exit ? 0.9 : 0.55;
    }

    /** Keyboard shortcut for starting a mode. */
    public void pick(GameMode mode) {
        if (pending != null) return;
        SliceRing ring = mode == GameMode.CLASSIC ? classic : zen;
        if (!ring.isReady()) return;
        ring.slice(-0.5);
        world.assets.audio.menuSelect();
        pending = () -> actions.play(mode);
        pendingDelay = 0.55;
    }

    public void render(GraphicsContext gc, View v, boolean muted) {
        title.render(gc, v);
        classic.render(gc, v);
        zen.render(gc, v);
        exit.render(gc, v);
        double a = MathUtil.clamp01((t - 1.6) * 1.5);
        gc.setGlobalAlpha(a * (0.75 + 0.25 * Math.sin(t * 2.4)));
        v.base(gc);
        TextFx.draw(gc, "SLICE A FRUIT TO BEGIN", View.W / 2, 640, Fonts.display(26), Color.web("#ffe1a8"), OUTLINE, 5, 2);
        gc.setGlobalAlpha(a);
        TextFx.draw(gc, "Click and drag to slice   •   M sound " + (muted ? "off" : "on") + "   •   F11 full screen   •   Esc pause",
                View.W / 2, 684, Fonts.body(15, true), HINT, OUTLINE, 4, 1);
        gc.setGlobalAlpha(1);
    }
}

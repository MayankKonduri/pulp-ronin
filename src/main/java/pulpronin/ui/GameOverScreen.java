package pulpronin.ui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import pulpronin.art.FruitKind;
import pulpronin.core.GameMode;
import pulpronin.core.ScoreKeeper;
import pulpronin.core.World;
import pulpronin.gfx.Fonts;
import pulpronin.gfx.TextFx;
import pulpronin.gfx.View;
import pulpronin.util.MathUtil;

/**
 * Results screen: the final score counts up with ticking sounds, a "NEW BEST!" stamp slams down for records,
 * and two sliceable rings offer Retry and Menu (Enter / Esc work too).
 */
public final class GameOverScreen {
    /** What the screen can ask the game to do. */
    public interface Actions {
        void retry();

        void menu();
    }

    private static final Color OUTLINE = Color.rgb(30, 8, 2);
    private static final LinearGradient TITLE_FILL = new LinearGradient(0, -40, 0, 40, false, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#ffe9c2")), new Stop(0.45, Color.web("#ff8a3d")), new Stop(1, Color.web("#b3160d")));
    private static final LinearGradient SCORE_FILL = new LinearGradient(0, -36, 0, 36, false, CycleMethod.NO_CYCLE,
            new Stop(0, Color.WHITE), new Stop(0.6, Color.web("#ffd66b")), new Stop(1, Color.web("#e88a1a")));

    private final World world;
    private final Actions actions;
    private final SliceRing retry, menu;
    private double t;
    private String title = "GAME OVER", reason = "";
    private int score, best, sliced, bestCombo, accuracy;
    private double elapsed;
    private boolean newBest;
    private int shown;
    private boolean fanfarePlayed;
    private Runnable pending;
    private double pendingDelay;

    public GameOverScreen(World world, Actions actions) {
        this.world = world;
        this.actions = actions;
        retry = new SliceRing(world, FruitKind.APPLE, "RETRY", View.W / 2 - 175, 575, 82);
        menu = new SliceRing(world, FruitKind.LEMON, "MENU", View.W / 2 + 175, 575, 82);
    }

    public void show(GameMode mode, ScoreKeeper sk, int best, boolean newBest, String title, String reason) {
        this.title = title;
        this.reason = reason;
        this.score = sk.score;
        this.best = best;
        this.newBest = newBest;
        this.sliced = sk.sliced;
        this.bestCombo = sk.bestCombo;
        this.accuracy = sk.accuracyPercent();
        this.elapsed = sk.elapsed;
        t = 0;
        shown = 0;
        fanfarePlayed = false;
        pending = null;
        retry.reset(1.3);
        menu.reset(1.45);
        retry.sub = mode.title;
        menu.sub = "";
    }

    public void update(double dt) {
        t += dt;
        retry.update(dt);
        menu.update(dt);
        double p = MathUtil.clamp01((t - 0.6) / 1.1);
        int target = (int) Math.round(score * MathUtil.easeOutCubic(p));
        if (target != shown) {
            shown = target;
            world.assets.audio.tick();
        }
        if (newBest && !fanfarePlayed && p >= 1) {
            fanfarePlayed = true;
            world.assets.audio.fanfare();
            world.particles.stars(View.W / 2 + 215, 318, 30, Color.web("#ffd34d"), 90);
            world.camera.addTrauma(0.2);
        }
        if (pending != null) {
            pendingDelay -= dt;
            if (pendingDelay <= 0) {
                Runnable r = pending;
                pending = null;
                r.run();
            }
        }
    }

    public void testBlade() {
        if (pending != null) return;
        var segs = world.blade.segments();
        if (retry.test(segs)) choose(retry, actions::retry);
        else if (menu.test(segs)) choose(menu, actions::menu);
    }

    private void choose(SliceRing ring, Runnable action) {
        ring.slice();
        world.assets.audio.menuSelect();
        pending = action;
        pendingDelay = 0.5;
    }

    public void keyRetry() {
        if (pending == null && t > 0.8) {
            if (retry.isReady()) choose(retry, actions::retry);
            else actions.retry();
        }
    }

    public void keyMenu() {
        if (pending == null && t > 0.8) {
            if (menu.isReady()) {
                menu.slice(0.6);
                world.assets.audio.menuSelect();
                pending = actions::menu;
                pendingDelay = 0.5;
            } else {
                actions.menu();
            }
        }
    }

    public void renderBackdrop(GraphicsContext gc, View v) {
        v.base(gc);
        gc.setFill(Color.rgb(12, 5, 2, 0.55 * MathUtil.clamp01(t * 2)));
        gc.fillRect(-60, -60, View.W + 120, View.H + 120);
    }

    public void render(GraphicsContext gc, View v) {
        double a = MathUtil.clamp01(t * 2.5);
        gc.setGlobalAlpha(a);
        v.base(gc);
        double px = View.W / 2 - 330, py = 128, pw = 660, ph = 340;
        gc.setFill(Color.rgb(22, 11, 5, 0.78));
        gc.fillRoundRect(px, py, pw, ph, 28, 28);
        gc.setStroke(Color.rgb(255, 205, 130, 0.85));
        gc.setLineWidth(2);
        gc.strokeRoundRect(px, py, pw, ph, 28, 28);
        gc.setStroke(Color.rgb(255, 205, 130, 0.3));
        gc.setLineWidth(1);
        gc.strokeRoundRect(px + 8, py + 8, pw - 16, ph - 16, 22, 22);

        double pop = MathUtil.easeOutBack(MathUtil.clamp01(t / 0.45));
        v.local(gc, View.W / 2, 186, 0, pop, pop);
        TextFx.draw(gc, title, 0, 0, Fonts.display(82), TITLE_FILL, OUTLINE, 10, 4);
        v.base(gc);
        TextFx.draw(gc, reason, View.W / 2, 246, Fonts.body(21, true), Color.web("#f7e3c6"), OUTLINE, 4, 1);
        TextFx.draw(gc, "SCORE", View.W / 2, 286, Fonts.body(17, true), Color.web("#ffcf7a"), OUTLINE, 3, 0);
        TextFx.draw(gc, Integer.toString(shown), View.W / 2, 336, Fonts.display(70), SCORE_FILL, OUTLINE, 9, 3);
        TextFx.draw(gc, "BEST  " + Math.max(best, score), View.W / 2, 392, Fonts.body(19, true), Color.web("#f7e3c6"), OUTLINE, 4, 1);
        int secs = (int) elapsed;
        String stats = "Sliced " + sliced + "     •     Best combo " + bestCombo + "     •     Accuracy "
                + accuracy + "%     •     " + String.format("%d:%02d", secs / 60, secs % 60);
        TextFx.draw(gc, stats, View.W / 2, 432, Fonts.body(16, true), Color.web("#d9c2a2"), OUTLINE, 3, 0);
        gc.setGlobalAlpha(1);

        if (newBest && fanfarePlayed) renderStamp(gc, v);
        retry.render(gc, v);
        menu.render(gc, v);
        gc.setGlobalAlpha(MathUtil.clamp01(t - 1.6));
        v.base(gc);
        TextFx.draw(gc, "Slice a fruit  •  Enter: retry  •  Esc: menu", View.W / 2, 696, Fonts.body(15, true),
                Color.web("#f3dcc0"), OUTLINE, 4, 1);
        gc.setGlobalAlpha(1);
    }

    /** Red ink "NEW BEST!" stamp that slams onto the panel. */
    private void renderStamp(GraphicsContext gc, View v) {
        double st = MathUtil.clamp01((t - 1.7) / 0.22);
        double s = 2.4 - 1.4 * MathUtil.easeOutCubic(st);
        gc.setGlobalAlpha(MathUtil.clamp01(st * 3));
        v.local(gc, View.W / 2 + 215, 318, -0.2, s, s);
        gc.setStroke(Color.web("#e0261b"));
        gc.setLineWidth(4);
        gc.strokeRoundRect(-92, -30, 184, 60, 14, 14);
        gc.setLineWidth(1.5);
        gc.strokeRoundRect(-85, -23, 170, 46, 10, 10);
        TextFx.draw(gc, "NEW BEST!", 0, 1, Fonts.display(36), Color.web("#ff3b2b"), Color.rgb(255, 245, 230, 0.9), 4, 0);
        gc.setGlobalAlpha(1);
    }
}

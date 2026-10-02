package pulpronin.ui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import pulpronin.art.FruitKind;
import pulpronin.art.MiscArt;
import pulpronin.core.Assets;
import pulpronin.core.GameMode;
import pulpronin.core.ScoreKeeper;
import pulpronin.entity.PowerUp;
import pulpronin.gfx.Fonts;
import pulpronin.gfx.TextFx;
import pulpronin.gfx.View;
import pulpronin.util.MathUtil;

/**
 * In-game heads-up display: score (with a rolling counter and bump animation), best score, the three paper
 * lanterns that represent lives (a lantern burns out when a fruit is dropped), the Zen countdown and timers
 * for active power-ups.
 */
public final class Hud {
    private static final Color OUTLINE = Color.rgb(35, 12, 3);
    private static final LinearGradient SCORE_FILL = new LinearGradient(0, -22, 0, 22, false, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#fffbe8")), new Stop(0.55, Color.web("#ffd36b")), new Stop(1, Color.web("#f08a1c")));

    private final Assets assets;
    private final double[] lostAnim = new double[ScoreKeeper.MAX_LIVES];
    private int lastLives = ScoreKeeper.MAX_LIVES;
    private double t;

    public Hud(Assets assets) {
        this.assets = assets;
    }

    public void reset() {
        lastLives = ScoreKeeper.MAX_LIVES;
        java.util.Arrays.fill(lostAnim, 0);
    }

    public void update(double dt, ScoreKeeper score) {
        t += dt;
        if (score.lives < lastLives) {
            for (int i = score.lives; i < lastLives && i < lostAnim.length; i++) lostAnim[i] = 1;
        }
        lastLives = score.lives;
        for (int i = 0; i < lostAnim.length; i++) lostAnim[i] = Math.max(0, lostAnim[i] - dt * 0.9);
    }

    /**
     * @param timers remaining seconds for FROST, GOLD, FRENZY (index = ordinal)
     */
    public void render(GraphicsContext gc, View v, GameMode mode, ScoreKeeper score, int best, double[] timers, double zenLeft) {
        // Score with a little melon-slice badge.
        v.base(gc);
        gc.drawImage(assets.sprites(FruitKind.WATERMELON).face, 22, 26, 46, 46);
        double bump = 1 + score.bump * 0.18;
        v.local(gc, 80, 50, 0, bump, bump);
        String text = Integer.toString((int) Math.round(score.displayed));
        TextFx.drawLeft(gc, text, 0, 0, Fonts.display(50), SCORE_FILL, OUTLINE, 8, 3);
        v.base(gc);
        TextFx.drawLeft(gc, "BEST " + Math.max(best, score.score), 82, 92, Fonts.body(17, true),
                Color.web("#f6e3c4"), OUTLINE, 4, 1.5);

        if (mode == GameMode.CLASSIC) {
            renderLanterns(gc, v, score.lives);
        } else {
            renderZenClock(gc, v, zenLeft);
        }
        renderPowerUps(gc, v, timers);
    }

    private void renderLanterns(GraphicsContext gc, View v, int lives) {
        double size = MiscArt.LANTERN_SIZE;
        for (int i = 0; i < ScoreKeeper.MAX_LIVES; i++) {
            double x = View.W - 158 + i * 52, y = 52;
            double sway = Math.sin(t * 1.6 + i * 1.3) * 0.06;
            double la = lostAnim[i];
            double shake = la > 0 ? Math.sin(la * 60) * 6 * la : 0;
            v.local(gc, x + shake, y - 12, sway);
            gc.translate(0, 12);
            boolean lit = i < lives;
            gc.drawImage(lit ? assets.misc.lanternLit : assets.misc.lanternDark, -size / 2, -size / 2, size, size);
            if (!lit && la > 0) {
                // The flame dies: fading glow and a curl of smoke.
                gc.setGlobalAlpha(la);
                gc.drawImage(assets.misc.lanternLit, -size / 2, -size / 2, size, size);
                double rise = (1 - la) * 40;
                gc.setGlobalAlpha(la * 0.7);
                gc.drawImage(assets.misc.smoke, -14, -30 - rise, 28 + rise * 0.4, 28 + rise * 0.4);
                gc.setGlobalAlpha(1);
            }
        }
    }

    private void renderZenClock(GraphicsContext gc, View v, double left) {
        int secs = (int) Math.ceil(Math.max(0, left));
        String text = String.format("%d:%02d", secs / 60, secs % 60);
        boolean hurry = left < 10;
        double pulse = hurry ? 1 + 0.08 * Math.max(0, Math.sin(t * 10)) : 1;
        v.local(gc, View.W - 92, 50, 0, pulse, pulse);
        Color c = hurry ? Color.web("#ff6a4d") : Color.web("#fff1d6");
        TextFx.draw(gc, text, 0, 0, Fonts.display(48), c, OUTLINE, 8, 3);
        v.base(gc);
        TextFx.draw(gc, "ZEN", View.W - 92, 90, Fonts.body(15, true), Color.web("#9fe0c8"), OUTLINE, 4, 1);
    }

    private void renderPowerUps(GraphicsContext gc, View v, double[] timers) {
        PowerUp[] all = PowerUp.values();
        int active = 0;
        for (double tm : timers) if (tm > 0) active++;
        if (active == 0) return;
        double w = 170, gap = 14;
        double x = View.W / 2 - (active * w + (active - 1) * gap) / 2;
        v.base(gc);
        for (int i = 0; i < all.length; i++) {
            if (timers[i] <= 0) continue;
            PowerUp p = all[i];
            double frac = MathUtil.clamp01(timers[i] / p.duration);
            gc.setFill(Color.rgb(15, 8, 4, 0.6));
            gc.fillRoundRect(x, 22, w, 40, 20, 20);
            gc.setStroke(p.color);
            gc.setLineWidth(2);
            gc.strokeRoundRect(x, 22, w, 40, 20, 20);
            gc.setFill(p.color.deriveColor(0, 1, 1, 0.85));
            gc.fillRoundRect(x + 8, 50, (w - 16) * frac, 6, 6, 6);
            String label = p == PowerUp.GOLD ? "x2 POINTS" : p.name();
            TextFx.draw(gc, label, x + w / 2, 36, Fonts.display(20), Color.WHITE, OUTLINE, 4, 0);
            x += w + gap;
        }
    }
}

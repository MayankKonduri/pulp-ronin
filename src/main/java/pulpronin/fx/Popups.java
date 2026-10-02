package pulpronin.fx;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import pulpronin.gfx.Fonts;
import pulpronin.gfx.TextFx;
import pulpronin.gfx.View;
import pulpronin.util.MathUtil;

import java.util.ArrayList;

/**
 * Floating text: "+1" score ticks, big combo call-outs, centre-screen banners and the red miss markers.
 * Every popup "pops" in with an overshooting scale animation, drifts, and fades out. Popups run in real time
 * so they stay readable during slow motion.
 */
public final class Popups {
    private static final int SCORE = 0, COMBO = 1, BANNER = 2, MISS = 3;
    private static final Color OUTLINE = Color.rgb(35, 12, 4);

    private static final class Pop {
        int style;
        String text, sub;
        double x, y, vy, age, life, size, delay;
        Paint fill;
        Color accent;
    }

    private final ArrayList<Pop> pops = new ArrayList<>();

    public void score(double x, double y, String text, Color color) {
        Pop p = add(SCORE, x, y - 10, 0.75);
        p.text = text;
        p.size = 30;
        p.vy = -55;
        p.fill = color;
    }

    public void combo(double x, double y, int count, int bonus) {
        Pop p = add(COMBO, MathUtil.clamp(x, 170, View.W - 170), MathUtil.clamp(y, 110, View.H - 140), 1.35);
        p.text = count + " FRUIT COMBO";
        p.sub = "+" + bonus;
        p.size = 34 + Math.min(5, count - 3) * 4;
        p.vy = -22;
        Color a = count >= 6 ? Color.web("#ffe26b") : (count >= 5 ? Color.web("#ff7ad9") : (count >= 4 ? Color.web("#7fe0ff") : Color.web("#ffb347")));
        p.accent = a;
        p.fill = new LinearGradient(0, -p.size / 2, 0, p.size / 2, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.WHITE), new Stop(0.5, a.interpolate(Color.WHITE, 0.3)), new Stop(1, a));
    }

    public void banner(String text, String sub, Color color, double life) {
        Pop p = add(BANNER, View.W / 2, View.H * 0.36, life);
        p.text = text;
        p.sub = sub;
        p.size = 76;
        p.accent = color;
        p.fill = new LinearGradient(0, -38, 0, 38, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.WHITE), new Stop(0.45, color.interpolate(Color.WHITE, 0.25)), new Stop(1, color.darker()));
    }

    public void miss(double x) {
        Pop p = add(MISS, MathUtil.clamp(x, 40, View.W - 40), View.H - 46, 1.3);
        p.size = 22;
    }

    private Pop add(int style, double x, double y, double life) {
        Pop p = new Pop();
        p.style = style;
        p.x = x;
        p.y = y;
        p.life = life;
        pops.add(p);
        return p;
    }

    public void clear() {
        pops.clear();
    }

    public void update(double realDt) {
        for (int i = pops.size() - 1; i >= 0; i--) {
            Pop p = pops.get(i);
            p.age += realDt;
            p.y += p.vy * realDt;
            p.vy *= Math.max(0, 1 - realDt * 1.5);
            if (p.age >= p.life) pops.remove(i);
        }
    }

    public void render(GraphicsContext gc, View v) {
        for (Pop p : pops) {
            double t = p.age;
            double pop = t < 0.18 ? MathUtil.easeOutBack(t / 0.18) : 1;
            double fadeT = Math.min(0.35, p.life * 0.4);
            double alpha = MathUtil.clamp01((p.life - t) / fadeT) * MathUtil.clamp01(t / 0.05 + 0.3);
            gc.setGlobalAlpha(alpha);
            switch (p.style) {
                case SCORE:
                    v.local(gc, p.x, p.y, 0, pop, pop);
                    TextFx.draw(gc, p.text, 0, 0, Fonts.display(p.size), p.fill, OUTLINE, 5, 2);
                    break;
                case COMBO: {
                    v.local(gc, p.x, p.y, -0.06, pop, pop);
                    TextFx.draw(gc, p.text, 0, 0, Fonts.display(p.size), p.fill, OUTLINE, 7, 3);
                    TextFx.draw(gc, p.sub, 0, p.size * 0.95, Fonts.display(p.size * 1.25), p.fill, OUTLINE, 7, 3);
                    break;
                }
                case BANNER: {
                    double s = pop * (1 + Math.max(0, t - 0.18) * 0.04);
                    v.local(gc, p.x, p.y, 0, s, s);
                    TextFx.draw(gc, p.text, 0, 0, Fonts.display(p.size), p.fill, OUTLINE, 9, 4);
                    if (p.sub != null) {
                        TextFx.draw(gc, p.sub, 0, p.size * 0.78, Fonts.body(24, true), Color.web("#fff3dd"), OUTLINE, 5, 2);
                    }
                    break;
                }
                case MISS: {
                    v.local(gc, p.x, p.y, 0, pop * 1.1, pop * 1.1);
                    double s = p.size;
                    gc.setLineCap(StrokeLineCap.ROUND);
                    gc.setStroke(Color.rgb(255, 255, 255, 0.9));
                    gc.setLineWidth(11);
                    gc.strokeLine(-s / 2, -s / 2, s / 2, s / 2);
                    gc.strokeLine(-s / 2, s / 2, s / 2, -s / 2);
                    gc.setStroke(Color.web("#e0261b"));
                    gc.setLineWidth(6.5);
                    gc.strokeLine(-s / 2, -s / 2, s / 2, s / 2);
                    gc.strokeLine(-s / 2, s / 2, s / 2, -s / 2);
                    break;
                }
                default:
                    break;
            }
        }
        gc.setGlobalAlpha(1);
    }
}

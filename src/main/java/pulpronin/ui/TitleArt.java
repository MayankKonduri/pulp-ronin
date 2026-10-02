package pulpronin.ui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import javafx.geometry.VPos;
import pulpronin.gfx.Fonts;
import pulpronin.gfx.TextFx;
import pulpronin.gfx.View;
import pulpronin.util.MathUtil;

/**
 * The animated "PULP RONIN" logo: letters drop in one by one with a bounce, a shine sweeps across them,
 * juice drips from a few letters, and every few seconds a katana slash streaks through the title.
 */
public final class TitleArt {
    private static final String TITLE = "PULP RONIN";
    private static final String SUBTITLE = "THE WAY OF THE JUICY BLADE";
    private static final double SIZE = 124;
    private static final double SPACING = 5;
    private static final Color OUTLINE = Color.web("#2a0c03");
    private static final int[] DRIP_LETTERS = {1, 7, 9};

    private final double cx, cy;
    private final double[] letterX = new double[TITLE.length()];
    private double left, right;
    private double t;
    private double slashT = -1;
    private double nextSlash = 2.4;
    private Runnable onSlash;

    public TitleArt(double cx, double cy) {
        this.cx = cx;
        this.cy = cy;
    }

    public void setOnSlash(Runnable r) {
        onSlash = r;
    }

    public void reset() {
        t = 0;
        slashT = -1;
        nextSlash = 2.4;
    }

    private void layout() {
        Font f = Fonts.display(SIZE);
        double total = 0;
        double[] w = new double[TITLE.length()];
        for (int i = 0; i < TITLE.length(); i++) {
            w[i] = Fonts.width(f, String.valueOf(TITLE.charAt(i)));
            if (TITLE.charAt(i) == ' ') w[i] *= 0.8;
            total += w[i] + (i < TITLE.length() - 1 ? SPACING : 0);
        }
        double x = cx - total / 2;
        left = x;
        right = x + total;
        for (int i = 0; i < TITLE.length(); i++) {
            letterX[i] = x + w[i] / 2;
            x += w[i] + SPACING;
        }
    }

    public void update(double dt) {
        t += dt;
        if (t > nextSlash && slashT < 0) {
            slashT = 0;
            if (onSlash != null) onSlash.run();
        }
        if (slashT >= 0) {
            slashT += dt;
            if (slashT > 0.75) {
                slashT = -1;
                nextSlash = t + 6.5;
            }
        }
    }

    public void render(GraphicsContext gc, View v) {
        layout();
        Font f = Fonts.display(SIZE);
        double width = right - left;
        double sweep = ((t * 0.32) % 1.7 - 0.35) * width + left;
        LinearGradient fill = new LinearGradient(0, -SIZE * 0.42, 0, SIZE * 0.42, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#fff6c8")), new Stop(0.42, Color.web("#ffc93f")),
                new Stop(0.72, Color.web("#ff7a1a")), new Stop(1, Color.web("#b81e10")));

        // Drips go behind the letters.
        for (int li : DRIP_LETTERS) {
            double p = MathUtil.clamp01((t - 0.15 - li * 0.07) / 0.55);
            if (p < 1) continue;
            drawDrip(gc, v, letterX[li] + (li == 1 ? -10 : 6), cy + SIZE * 0.33, li);
        }

        for (int i = 0; i < TITLE.length(); i++) {
            char ch = TITLE.charAt(i);
            if (ch == ' ') continue;
            double p = MathUtil.clamp01((t - 0.15 - i * 0.07) / 0.55);
            if (p <= 0) continue;
            double drop = -170 * (1 - MathUtil.easeOutBounce(p));
            double tilt = (i % 2 == 0 ? -1 : 1) * 0.03;
            gc.setGlobalAlpha(MathUtil.clamp01(p * 4));
            String s = String.valueOf(ch);
            v.local(gc, letterX[i] + 5, cy + drop + 8, tilt);
            gc.setFont(f);
            gc.setTextAlign(TextAlignment.CENTER);
            gc.setTextBaseline(VPos.CENTER);
            gc.setLineJoin(StrokeLineJoin.ROUND);
            gc.setFill(Color.rgb(0, 0, 0, 0.4));
            gc.fillText(s, 0, 0);
            v.local(gc, letterX[i], cy + drop, tilt);
            gc.setStroke(OUTLINE);
            gc.setLineWidth(13);
            gc.strokeText(s, 0, 0);
            gc.setStroke(Color.web("#6b2208"));
            gc.setLineWidth(6);
            gc.strokeText(s, 0, 0);
            gc.setFill(fill);
            gc.fillText(s, 0, 0);
            double bx = sweep - letterX[i];
            gc.setFill(new LinearGradient(bx - 70, -70, bx + 70, 70, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(255, 255, 255, 0)), new Stop(0.5, Color.rgb(255, 255, 255, 0.7)),
                    new Stop(1, Color.rgb(255, 255, 255, 0))));
            gc.fillText(s, 0, 0);
        }
        gc.setGlobalAlpha(MathUtil.clamp01((t - 1.1) * 2));
        drawSpaced(gc, v, SUBTITLE, cx, cy + SIZE * 0.68, Fonts.body(21, true), 3.2);
        gc.setGlobalAlpha(1);
        if (slashT >= 0) drawSlash(gc, v);
    }

    private void drawSpaced(GraphicsContext gc, View v, String text, double x, double y, Font font, double spacing) {
        double total = 0;
        for (int i = 0; i < text.length(); i++) total += Fonts.width(font, String.valueOf(text.charAt(i))) + spacing;
        total -= spacing;
        double px = x - total / 2;
        v.base(gc);
        // Decorative rules either side of the subtitle.
        gc.setStroke(Color.rgb(255, 214, 150, 0.7));
        gc.setLineWidth(1.5);
        gc.strokeLine(px - 90, y, px - 18, y);
        gc.strokeLine(px + total + 18, y, px + total + 90, y);
        for (int i = 0; i < text.length(); i++) {
            String ch = String.valueOf(text.charAt(i));
            double w = Fonts.width(font, ch);
            TextFx.draw(gc, ch, px + w / 2, y, font, Color.web("#fbe8c8"), Color.rgb(40, 14, 3), 4, 2);
            px += w + spacing;
        }
    }

    /** A juice drip that slowly lengthens, lets a drop fall, and starts again. */
    private void drawDrip(GraphicsContext gc, View v, double x, double y, int seed) {
        double period = 2.6 + seed * 0.37;
        double phase = ((t + seed * 0.9) % period) / period;
        double len = 6 + 26 * phase * phase;
        v.base(gc);
        Color dark = Color.web("#8e1010"), light = Color.web("#e8392c");
        gc.setFill(new LinearGradient(x - 4, 0, x + 4, 0, false, CycleMethod.NO_CYCLE,
                new Stop(0, dark), new Stop(0.4, light), new Stop(1, dark)));
        gc.fillRoundRect(x - 3.5, y - 6, 7, len + 6, 7, 7);
        double bulb = 4 + 2.5 * phase;
        gc.fillOval(x - bulb, y + len - bulb, bulb * 2, bulb * 2);
        gc.setFill(Color.rgb(255, 255, 255, 0.5));
        gc.fillOval(x - bulb * 0.5, y + len - bulb * 0.7, bulb * 0.6, bulb * 0.6);
        // The drop that just fell.
        double fallT = ((t + seed * 0.9) % period);
        if (fallT < 0.6 && t > period) {
            double fy = y + 32 + 0.5 * 900 * fallT * fallT;
            gc.setGlobalAlpha(MathUtil.clamp01(1 - fallT / 0.6));
            gc.setFill(light);
            gc.fillOval(x - 3.5, fy - 4, 7, 9);
            gc.setGlobalAlpha(1);
        }
    }

    /** White-hot katana streak cutting diagonally through the title. */
    private void drawSlash(GraphicsContext gc, View v) {
        double grow = MathUtil.clamp01(slashT / 0.18);
        double fade = 1 - MathUtil.clamp01((slashT - 0.18) / 0.55);
        double x0 = left - 60, y0 = cy + 70, x1 = right + 60, y1 = cy - 60;
        double hx = x0 + (x1 - x0) * MathUtil.easeOutCubic(grow), hy = y0 + (y1 - y0) * MathUtil.easeOutCubic(grow);
        double ang = Math.atan2(y1 - y0, x1 - x0);
        double len = Math.hypot(hx - x0, hy - y0);
        double mx = (x0 + hx) / 2, my = (y0 + hy) / 2;
        v.local(gc, mx, my, ang);
        double[][] layers = {{16, 0.12}, {7, 0.35}, {2.4, 1.0}};
        for (double[] l : layers) {
            double w = l[0] * fade;
            gc.setGlobalAlpha(l[1] * fade);
            gc.setFill(l[1] < 1 ? Color.web("#ffe2a8") : Color.WHITE);
            gc.fillPolygon(new double[]{-len / 2, 0, len / 2, 0}, new double[]{0, -w, 0, w}, 4);
        }
        gc.setGlobalAlpha(1);
    }
}

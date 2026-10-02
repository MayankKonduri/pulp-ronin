package pulpronin.art;

import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import pulpronin.gfx.Argb;
import pulpronin.gfx.Noise;
import pulpronin.gfx.Pixmap;
import pulpronin.gfx.View;

import java.util.Random;

import static pulpronin.util.MathUtil.smoothstep;

/**
 * Procedurally generates the backdrop: a well-used cutting board made of oiled hardwood planks.
 *
 * <p>Each plank (and each piece either side of a butt joint) gets its own wood: growth rings are bands of a
 * scalar "age" field that is warped by fractal noise and swirled around knots. Fine fibres, open pores, bevelled
 * seams, a pool of warm lantern light and a vignette are layered on top. Finally, hundreds of faint knife
 * scratches and old stains are drawn with vector strokes to make the board look lived-in.
 */
public final class WoodBoard {
    /** Extra board around the visible area so camera shake never reveals an edge. */
    public static final double MARGIN = 34;
    private static final double PLANK_H = 148;
    private static final int PLANKS = 7;

    private static final class Piece {
        double seed, freq, warp, tone, hue, arch, archX;
        int light, mid, dark;
        double[][] knots; // x, y, rx, ry, strength
    }

    private WoodBoard() {
    }

    public static Pixmap compute(double pxPerUnit) {
        int w = (int) Math.ceil((View.W + 2 * MARGIN) * pxPerUnit);
        int h = (int) Math.ceil((View.H + 2 * MARGIN) * pxPerUnit);
        Random rnd = new Random(2024);
        double[] joints = new double[PLANKS];
        Piece[][] pieces = new Piece[PLANKS][2];
        for (int i = 0; i < PLANKS; i++) {
            joints[i] = rnd.nextDouble() < 0.3 ? 1e9 : 150 + rnd.nextDouble() * 980;
            for (int s = 0; s < 2; s++) {
                Piece p = new Piece();
                p.seed = rnd.nextDouble() * 100;
                p.freq = 0.07 + rnd.nextDouble() * 0.05;
                p.warp = 0.8 + rnd.nextDouble() * 0.7;
                // Flat-sawn boards show "cathedral" arches; quarter-sawn ones have straight grain.
                p.arch = rnd.nextDouble() < 0.55 ? (rnd.nextBoolean() ? 1 : -1) * (0.6 + rnd.nextDouble() * 0.8) : 0;
                p.archX = rnd.nextDouble() * 1280;
                p.tone = 0.86 + rnd.nextDouble() * 0.2;
                p.hue = rnd.nextDouble() * 2 - 1;
                int baseLight = Argb.hex(0xc68b53), baseMid = Argb.hex(0x9e6537), baseDark = Argb.hex(0x6a3d1f);
                int warm = p.hue > 0 ? Argb.hex(0x9a4f2e) : Argb.hex(0xc9994f);
                double hk = Math.abs(p.hue) * 0.28;
                p.light = Argb.scale(Argb.mix(baseLight, warm, hk), p.tone);
                p.mid = Argb.scale(Argb.mix(baseMid, warm, hk * 0.8), p.tone);
                p.dark = Argb.scale(Argb.mix(baseDark, warm, hk * 0.5), p.tone);
                int kn = rnd.nextDouble() < 0.55 ? 1 + rnd.nextInt(2) : 0;
                p.knots = new double[kn][];
                for (int k = 0; k < kn; k++) {
                    p.knots[k] = new double[]{rnd.nextDouble() * 1300 - 10, 30 + rnd.nextDouble() * (PLANK_H - 60),
                            6 + rnd.nextDouble() * 9, 4 + rnd.nextDouble() * 5, 0.6 + rnd.nextDouble() * 0.8};
                }
                pieces[i][s] = p;
            }
        }

        return Pixmap.render(w, h, (px, py) -> {
            double x = (px + 0.5) / pxPerUnit - MARGIN, y = (py + 0.5) / pxPerUnit - MARGIN;
            int pi = Math.max(0, Math.min(PLANKS - 1, (int) Math.floor((y + MARGIN) / PLANK_H)));
            double ly = (y + MARGIN) - pi * PLANK_H;
            int si = x < joints[pi] ? 0 : 1;
            Piece p = pieces[pi][si];

            // Growth-ring field: mostly parallel to the plank, bent into arches, gently warped by noise and
            // swirled around knots.
            double ax = (x - p.archX) / 430;
            double arch = p.arch * ax * ax * 55;
            double g = (ly + arch) * p.freq
                    + p.warp * Noise.fbm(x * 0.0018 + p.seed, ly * 0.007 + p.seed * 0.3, 4) * 4.2
                    + 0.3 * Noise.fbm(x * 0.008 + p.seed, ly * 0.03, 3)
                    + 0.8 * Noise.perlin(x * 0.0012 + p.seed, p.seed);
            double knotCore = 0;
            for (double[] k : p.knots) {
                double dx = (x - k[0]) / k[2], dy = (ly - k[1]) / k[3];
                double d2 = dx * dx + dy * dy;
                g += k[4] * 3.2 * Math.exp(-d2 * 0.12);
                if (d2 < 1.6) knotCore = Math.max(knotCore, 1 - d2 / 1.6);
            }
            double ring = g - Math.floor(g);
            // Soft latewood band that darkens gradually and ends in a crisper edge, as in real growth rings.
            double late = smoothstep(0.3, 0.82, ring) * (1 - smoothstep(0.86, 1.0, ring));
            double edge = smoothstep(0.78, 0.86, ring) * (1 - smoothstep(0.86, 0.93, ring));
            double fiber = Noise.perlin(x * 0.035 + p.seed, ly * 0.85) * 0.55
                    + Noise.perlin(x * 0.09, ly * 2.4 + p.seed) * 0.3
                    + Noise.perlin(x * 0.4, ly * 6) * 0.15;
            int col = Argb.mix(p.light, p.mid, 0.5 + 0.55 * Noise.fbm(x * 0.0025 + p.seed, ly * 0.04, 3));
            col = Argb.mix(col, p.dark, late * 0.42 + edge * 0.3);
            col = Argb.scale(col, 0.9 + 0.12 * fiber);
            double pore = Noise.perlin(x * 0.22 + p.seed, ly * 3.2);
            if (pore > 0.45) col = Argb.scale(col, 1 - (pore - 0.45) * 0.5);
            if (knotCore > 0) {
                double kr = Math.sin(knotCore * 18) * 0.5 + 0.5;
                col = Argb.mix(col, Argb.mix(Argb.hex(0x3a2210), Argb.hex(0x5a3518), kr), Math.pow(knotCore, 0.6) * 0.85);
            }

            // Bevelled seams between planks and at butt joints.
            if (ly < 1.4) col = Argb.scale(col, 0.32);
            else if (ly < 3.4) col = Argb.lighten(col, 0.1);
            if (PLANK_H - ly < 2.2) col = Argb.scale(col, 0.5);
            double jd = x - joints[pi];
            if (Math.abs(jd) < 1.3) col = Argb.scale(col, 0.32);
            else if (jd > 0 && jd < 3.0) col = Argb.lighten(col, 0.08);
            else if (jd < 0 && jd > -2.6) col = Argb.scale(col, 0.62);

            // Warm pool of lantern light from above plus a vignette toward the corners.
            double nx = (x - View.W / 2) / View.W, ny = (y - View.H * 0.42) / View.H;
            double light = 0.62 + 0.5 * Math.exp(-(nx * nx * 3.2 + Math.pow((y + 90) / 640, 2) * 1.0));
            double vig = 1 - 0.55 * smoothstep(0.3, 0.85, Math.sqrt(nx * nx * 1.1 + ny * ny * 1.4));
            col = Argb.scale(col, light * vig);
            return col;
        });
    }

    /** Adds knife scratches and old stains, then uploads the board. FX thread only. */
    public static Image finish(Pixmap raw, double pxPerUnit) {
        Canvas cv = new Canvas(raw.width, raw.height);
        GraphicsContext g = cv.getGraphicsContext2D();
        g.drawImage(raw.toImage(), 0, 0);
        g.setTransform(pxPerUnit, 0, 0, pxPerUnit, MARGIN * pxPerUnit, MARGIN * pxPerUnit);
        Random rnd = new Random(77);

        // Old, faint stains soaked into the wood.
        for (int i = 0; i < 9; i++) {
            double cx = 160 + rnd.nextDouble() * 960, cy = 120 + rnd.nextDouble() * 480, r = 30 + rnd.nextDouble() * 70;
            g.setFill(new RadialGradient(0, 0, cx, cy, r, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(60, 20, 10, 0.0)), new Stop(0.75, Color.rgb(70, 25, 10, 0.05)),
                    new Stop(0.92, Color.rgb(55, 18, 8, 0.10)), new Stop(1, Color.rgb(60, 20, 10, 0))));
            g.fillOval(cx - r, cy - r, r * 2, r * 2);
        }

        // Knife scratches: a pale cut line with a darker shadow line next to it.
        g.setLineCap(StrokeLineCap.ROUND);
        for (int i = 0; i < 320; i++) {
            double cx = View.W / 2 + rnd.nextGaussian() * 330, cy = View.H * 0.55 + rnd.nextGaussian() * 190;
            double ang = (rnd.nextBoolean() ? -0.45 : 0.4) + rnd.nextGaussian() * 0.55;
            double len = 10 + Math.pow(rnd.nextDouble(), 1.5) * 95;
            double dx = Math.cos(ang) * len / 2, dy = Math.sin(ang) * len / 2;
            g.setStroke(Color.rgb(30, 14, 4, 0.05 + rnd.nextDouble() * 0.08));
            g.setLineWidth(0.6 + rnd.nextDouble() * 0.6);
            g.strokeLine(cx - dx + 0.7, cy - dy + 0.9, cx + dx + 0.7, cy + dy + 0.9);
            g.setStroke(Color.rgb(255, 222, 175, 0.04 + rnd.nextDouble() * 0.09));
            g.setLineWidth(0.5 + rnd.nextDouble() * 0.8);
            g.strokeLine(cx - dx, cy - dy, cx + dx, cy + dy);
        }
        SnapshotParameters sp = new SnapshotParameters();
        sp.setFill(Color.BLACK);
        return cv.snapshot(sp, null);
    }
}

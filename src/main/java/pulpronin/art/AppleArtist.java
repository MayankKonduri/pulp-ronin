package pulpronin.art;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import pulpronin.gfx.Noise;

import java.util.Random;

import static pulpronin.gfx.Argb.hex;
import static pulpronin.gfx.Argb.lighten;
import static pulpronin.gfx.Argb.mix;
import static pulpronin.gfx.Argb.scale;
import static pulpronin.util.MathUtil.clamp01;
import static pulpronin.util.MathUtil.smoothstep;

/**
 * Apples: a slightly heart-shaped silhouette with a stem cavity, red streaks radiating from the stem over a
 * yellow-green ground colour, tiny pale lenticel dots, a stem and a veined leaf. The golden apple power-up
 * uses the same painter with a metallic gold palette. The cut face shows cream flesh and a star-shaped core.
 */
final class AppleArtist extends FruitArtist {
    private final int base, dark, ground, lenticel, cavity, flesh, fleshEdge, coreColor;
    private final Color stemDark, stemLight, leafDark, leafLight, seedDark, seedLight;

    private AppleArtist(int base, int dark, int ground, int lenticel, int cavity, int flesh, int fleshEdge,
                        int coreColor, Color leafDark, Color leafLight) {
        this.base = hex(base);
        this.dark = hex(dark);
        this.ground = hex(ground);
        this.lenticel = hex(lenticel);
        this.cavity = hex(cavity);
        this.flesh = hex(flesh);
        this.fleshEdge = hex(fleshEdge);
        this.coreColor = hex(coreColor);
        this.stemDark = Color.web("#4a2e14");
        this.stemLight = Color.web("#8b6534");
        this.leafDark = leafDark;
        this.leafLight = leafLight;
        this.seedDark = Color.web("#3b1f0c");
        this.seedLight = Color.web("#9a6232");
    }

    static AppleArtist red() {
        return new AppleArtist(0xc3141f, 0x6d0710, 0xd9b53c, 0xf3d9a2, 0x8c6a2c,
                0xfbf4da, 0xf1e6b8, 0xeedfb0, Color.web("#2f6c1d"), Color.web("#74b53e"));
    }

    static AppleArtist golden() {
        return new AppleArtist(0xe8b52c, 0x9a6410, 0xfde27a, 0xfff6c8, 0x8a6a1c,
                0xfff1b8, 0xffe07a, 0xf6d98a, Color.web("#2f6c1d"), Color.web("#86c24a"));
    }

    @Override
    public double shape(FruitKind k, double x, double y) {
        double dip = 0.085 * Math.exp(-sq(x / (k.rx * 0.30)));
        double ryEff = y < 0 ? k.ry * (1 - dip) : k.ry * 0.97;
        double rxEff = k.rx * (y < 0 ? 1.0 : 1 - 0.08 * (y / k.ry));
        double u = x / rxEff, v = y / ryEff;
        return Math.sqrt(u * u + v * v);
    }

    @Override
    public double padding() {
        return 26;
    }

    @Override
    public int skin(FruitKind k, double x, double y, double u, double v, double nz) {
        // Streaks radiate from the stem cavity at the top of the apple.
        double sx = x, sy = y + k.ry * 0.85;
        double ang = Math.atan2(sy, sx);
        double dist = Math.sqrt(sx * sx + sy * sy);
        double streak = Noise.fbm(ang * 9, dist * 0.04, 3);
        double blush = smoothstep(0.12, 0.72, 0.55 + 0.55 * Noise.fbm(x * 0.03 + 11, y * 0.03, 3) + 0.25 * u - 0.12 * v);
        int c = mix(ground, base, blush);
        c = mix(c, dark, clamp01(0.45 + 0.9 * streak) * 0.55 * blush);
        c = mix(c, lighten(base, 0.18), clamp01(-streak * 1.3) * 0.35 * blush);
        // Lenticels: sparse pale freckles.
        double[] cell = cell();
        Noise.worley(x * 0.55, y * 0.55, 21, cell);
        if (cell[0] < 0.12 && cell[2] < 0.45) c = mix(c, lenticel, 0.55 * (1 - cell[0] / 0.12));
        // Stem cavity: darker, slightly russeted dimple.
        double cav = Math.exp(-(sq(x / (k.rx * 0.26)) + sq((y + k.ry * 0.80) / (k.ry * 0.20))));
        c = mix(c, cavity, cav * 0.55);
        c = scale(c, 1 - 0.35 * cav);
        // Calyx at the bottom.
        double cal = Math.exp(-(sq(x / (k.rx * 0.12)) + sq((y - k.ry * 0.93) / (k.ry * 0.07))));
        c = scale(c, 1 - 0.3 * cal);
        return c;
    }

    @Override
    public void decorateSkin(GraphicsContext g, FruitKind k) {
        double sy = -k.ry * 0.78;
        // Stem: a dark outline stroke with a lighter core gives it a rounded look.
        g.setLineCap(StrokeLineCap.ROUND);
        g.setStroke(stemDark);
        g.setLineWidth(4.0);
        g.beginPath();
        g.moveTo(0, sy);
        g.bezierCurveTo(1, sy - 8, 3, sy - 14, 6.5, sy - 19);
        g.stroke();
        g.setStroke(stemLight);
        g.setLineWidth(1.6);
        g.beginPath();
        g.moveTo(-0.6, sy - 1);
        g.bezierCurveTo(0.3, sy - 8, 2.2, sy - 14, 5.6, sy - 18.5);
        g.stroke();

        // Leaf growing to the right of the stem.
        double bx = 3.5, by = sy - 12, tx = 27, ty = sy - 22;
        g.save();
        g.setFill(new LinearGradient(bx, by, tx, ty, false, CycleMethod.NO_CYCLE,
                new Stop(0, leafDark), new Stop(1, leafLight)));
        g.beginPath();
        g.moveTo(bx, by);
        g.bezierCurveTo(bx + 6, by - 11, tx - 8, ty - 8, tx, ty);
        g.bezierCurveTo(tx - 5, ty + 7, bx + 9, by + 6, bx, by);
        g.closePath();
        g.fill();
        g.setStroke(Color.rgb(20, 50, 10, 0.5));
        g.setLineWidth(0.6);
        g.stroke();
        // Midrib and veins.
        g.setStroke(Color.rgb(200, 235, 150, 0.6));
        g.setLineWidth(0.8);
        g.beginPath();
        g.moveTo(bx + 1, by);
        g.quadraticCurveTo((bx + tx) / 2, (by + ty) / 2 - 3, tx - 1, ty + 0.5);
        g.stroke();
        g.setLineWidth(0.45);
        for (int i = 1; i <= 4; i++) {
            double t = i / 5.0;
            double mx = bx + (tx - bx) * t, my = by + (ty - by) * t - 3 * Math.sin(Math.PI * t);
            g.strokeLine(mx, my, mx + 3.5, my - 4.5);
            g.strokeLine(mx, my, mx + 4.5, my + 2.5);
        }
        g.restore();
    }

    @Override
    public int face(FruitKind k, double x, double y, double r, double ang) {
        if (r > 0.975) return scale(mix(dark, base, 0.7), 0.95 + 0.08 * Noise.perlin(ang * 20, 2));
        int c = mix(flesh, fleshEdge, smoothstep(0.78, 0.975, r) * 0.7);
        double coreR = 0.27 + 0.06 * Math.cos(5 * ang + 0.3);
        double[] cell = cell();
        Noise.worley(x * 26, y * 26, 5, cell);
        c = scale(c, 0.97 + 0.05 * smoothstep(0, 0.4, cell[1] - cell[0]));
        if (cell[0] < 0.06 && cell[2] > 0.86) c = lighten(c, 0.4);
        if (r < coreR) {
            c = mix(c, coreColor, 0.55);
        }
        if (Math.abs(r - coreR) < 0.011) {
            c = scale(c, 0.88);
        }
        // Five seed pockets (carpels) arranged in a star.
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 2 / 5 + 0.3;
            double px = Math.cos(a) * 0.17, py = Math.sin(a) * 0.17;
            double dx = x - px, dy = y - py;
            double along = dx * Math.cos(a) + dy * Math.sin(a);
            double across = -dx * Math.sin(a) + dy * Math.cos(a);
            double e = sq(along / 0.115) + sq(across / 0.05);
            if (e < 1) c = mix(c, scale(coreColor, 0.86), 0.8 * (1 - e * e));
        }
        // Ring of vascular bundles.
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI * 2 / 10;
            double d = Math.hypot(x - Math.cos(a) * 0.47, y - Math.sin(a) * 0.47);
            if (d < 0.02) c = mix(c, hex(0xd8d39b), 0.6 * (1 - d / 0.02));
        }
        return c;
    }

    @Override
    public void decorateFace(GraphicsContext g, double R, FruitKind k) {
        Random rnd = new Random(3);
        for (int i = 0; i < 5; i++) {
            if (rnd.nextDouble() < 0.25) continue;
            double a = i * Math.PI * 2 / 5 + 0.3;
            g.save();
            g.translate(Math.cos(a) * R * 0.18, Math.sin(a) * R * 0.18);
            g.rotate(Math.toDegrees(a));
            seed(g, R * 0.15, R * 0.075, seedDark, seedLight);
            g.restore();
        }
    }
}

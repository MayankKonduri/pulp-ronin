package pulpronin.art;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import pulpronin.gfx.Noise;

import java.util.Random;

import static pulpronin.gfx.Argb.hex;
import static pulpronin.gfx.Argb.mix;
import static pulpronin.gfx.Argb.scale;
import static pulpronin.util.MathUtil.smoothstep;

/**
 * Dragon fruit (the Frenzy power-up): hot-pink skin with curling bracts whose tips fade to lime green,
 * and snow-white flesh speckled with tiny black seeds.
 */
final class DragonFruitArtist extends FruitArtist {
    @Override
    public double padding() {
        return 26;
    }

    @Override
    public int skin(FruitKind k, double x, double y, double u, double v, double nz) {
        int c = mix(hex(0x9c1555), hex(0xe63883), 0.55 + 0.5 * Noise.fbm(x * 0.035, y * 0.035, 4));
        c = mix(c, hex(0xff79b2), smoothstep(0.3, 0.8, Noise.fbm(x * 0.06 + 3, y * 0.06, 3)) * 0.35);
        c = scale(c, 0.95 + 0.08 * Noise.perlin(x * 0.8, y * 0.8));
        return c;
    }

    @Override
    public void decorateSkin(GraphicsContext g, FruitKind k) {
        // Leafy bracts grow in staggered rows and point upward like overlapping scales. Upper rows are drawn
        // first so the tips of lower bracts overlap the bases of the ones above, as on the real fruit.
        double[][] rows = {
                {-0.86, -0.32, 0.0, 0.32},
                {-0.42, -0.62, -0.2, 0.2, 0.62},
                {0.08, -0.82, -0.4, 0.0, 0.4, 0.82},
                {0.55, -0.6, -0.2, 0.2, 0.6},
        };
        Random rnd = new Random(5);
        for (double[] row : rows) {
            double v = row[0];
            for (int i = 1; i < row.length; i++) {
                double u = row[i] + rnd.nextGaussian() * 0.04;
                double ax = u * k.rx * Math.sqrt(Math.max(0.05, 1 - v * v));
                double ay = v * k.ry;
                double dir = Math.toRadians(-90 + u * 62 + rnd.nextGaussian() * 6);
                double len = (v < -0.7 ? 19 : 17) + rnd.nextDouble() * 4 + (Math.abs(u) > 0.7 ? 3 : 0);
                double wid = 13 + rnd.nextDouble() * 3;
                bract(g, ax, ay, dir, len, wid);
            }
        }
    }

    private static void bract(GraphicsContext g, double ax, double ay, double dir, double len, double wid) {
        double dx = Math.cos(dir), dy = Math.sin(dir), nx = -dy, ny = dx;
        double tx = ax + dx * len + nx * 2, ty = ay + dy * len + ny * 2;
        double b1x = ax + nx * wid / 2, b1y = ay + ny * wid / 2;
        double b2x = ax - nx * wid / 2, b2y = ay - ny * wid / 2;
        double c1x = ax + nx * wid * 0.55 + dx * len * 0.5, c1y = ay + ny * wid * 0.55 + dy * len * 0.5;
        double c2x = ax - nx * wid * 0.45 + dx * len * 0.55, c2y = ay - ny * wid * 0.45 + dy * len * 0.55;
        // Contact shadow on the skin below the flap.
        g.setFill(Color.rgb(70, 0, 25, 0.3));
        g.beginPath();
        g.moveTo(b1x + 1.2, b1y + 2.2);
        g.quadraticCurveTo(c1x + 1.2, c1y + 2.2, tx + 1.2, ty + 2.2);
        g.quadraticCurveTo(c2x + 1.2, c2y + 2.2, b2x + 1.2, b2y + 2.2);
        g.closePath();
        g.fill();
        g.setFill(new LinearGradient(ax, ay, tx, ty, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#c9246b")), new Stop(0.45, Color.web("#f0649e")),
                new Stop(0.68, Color.web("#f59ab9")), new Stop(0.82, Color.web("#cddb55")), new Stop(1, Color.web("#73ad32"))));
        g.beginPath();
        g.moveTo(b1x, b1y);
        g.quadraticCurveTo(c1x, c1y, tx, ty);
        g.quadraticCurveTo(c2x, c2y, b2x, b2y);
        g.quadraticCurveTo(ax - dx * 3, ay - dy * 3, b1x, b1y);
        g.closePath();
        g.fill();
        g.setStroke(Color.rgb(120, 10, 50, 0.35));
        g.setLineWidth(0.5);
        g.stroke();
        g.setStroke(Color.rgb(255, 225, 238, 0.5));
        g.setLineWidth(0.7);
        g.beginPath();
        g.moveTo(ax + dx * 2, ay + dy * 2);
        g.quadraticCurveTo(ax + dx * len * 0.5 + nx, ay + dy * len * 0.5 + ny, ax + dx * len * 0.85 + nx * 1.6, ay + dy * len * 0.85 + ny * 1.6);
        g.stroke();
    }

    @Override
    public int face(FruitKind k, double x, double y, double r, double ang) {
        if (r > 0.955) return scale(hex(0xe2327c), 0.95 + 0.06 * Noise.perlin(ang * 20, 1));
        if (r > 0.925) return mix(hex(0xf7e7ee), hex(0xf28ab8), (r - 0.925) / 0.03);
        int c = mix(hex(0xfbfaf4), hex(0xf1eee4), smoothstep(0.2, 0.9, r));
        double[] cell = cell();
        Noise.worley(x * 16, y * 16, 41, cell);
        c = scale(c, 0.98 + 0.03 * cell[2]);
        if (cell[2] < 0.78) {
            double s = 1 - smoothstep(0.11, 0.17, cell[0]);
            c = mix(c, hex(0x15100d), s);
            if (cell[0] < 0.05) c = mix(c, hex(0x8a7a70), 0.4);
        }
        return c;
    }
}

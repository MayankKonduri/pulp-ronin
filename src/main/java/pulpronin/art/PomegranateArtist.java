package pulpronin.art;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import pulpronin.gfx.Noise;

import static pulpronin.gfx.Argb.hex;
import static pulpronin.gfx.Argb.lighten;
import static pulpronin.gfx.Argb.mix;
import static pulpronin.gfx.Argb.scale;
import static pulpronin.util.MathUtil.smoothstep;

/**
 * Pomegranate: leathery mottled red skin with a pointed crown, and a cross-section packed with ruby arils
 * (cellular noise cells, each with its own glossy highlight) separated by cream membranes.
 */
final class PomegranateArtist extends FruitArtist {
    @Override
    public double padding() {
        return 22;
    }

    @Override
    public int skin(FruitKind k, double x, double y, double u, double v, double nz) {
        int c = mix(hex(0x6e0c1b), hex(0xb3202f), 0.5 + 0.5 * Noise.fbm(x * 0.04, y * 0.04, 4));
        double p = smoothstep(0.35, 0.75, 0.5 + 0.5 * Noise.fbm(x * 0.03 + 21, y * 0.03 - 4, 3));
        c = mix(c, hex(0xc96f4c), p * 0.42);
        c = scale(c, 0.91 + 0.11 * Noise.perlin(x * 0.5, y * 0.5));
        double[] cell = cell();
        Noise.worley(x * 0.6, y * 0.6, 29, cell);
        if (cell[0] < 0.1 && cell[2] < 0.3) c = scale(c, 0.8);
        // Faint ribs running toward the crown.
        double ang = Math.atan2(y + k.ry, x);
        c = scale(c, 0.97 + 0.04 * Math.sin(ang * 26));
        return c;
    }

    @Override
    public void decorateSkin(GraphicsContext g, FruitKind k) {
        double top = -k.ry * 0.88;
        // Crown tube.
        g.setFill(new LinearGradient(-7, 0, 7, 0, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#5e0f18")), new Stop(0.45, Color.web("#a8323a")), new Stop(1, Color.web("#4a0a12"))));
        g.beginPath();
        g.moveTo(-6.5, top + 4);
        g.lineTo(-7.5, top - 9);
        g.lineTo(7.5, top - 9);
        g.lineTo(6.5, top + 4);
        g.closePath();
        g.fill();
        // Sepals forming the crown points.
        int n = 6;
        for (int i = 0; i < n; i++) {
            double t = (i + 0.5) / n;
            double bx = -8 + 16 * t;
            double lean = (t - 0.5) * 10;
            g.setFill(i % 2 == 0 ? Color.web("#8e2430") : Color.web("#b03a3e"));
            g.beginPath();
            g.moveTo(bx - 3.2, top - 8);
            g.lineTo(bx + lean, top - 17 - (i % 2) * 2);
            g.lineTo(bx + 3.2, top - 8);
            g.closePath();
            g.fill();
        }
        g.setFill(new RadialGradient(0, 0, 0, top - 9, 7, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#1e0306")), new Stop(1, Color.web("#5a0d16"))));
        g.fillOval(-7, top - 11, 14, 4);
    }

    @Override
    public int face(FruitKind k, double x, double y, double r, double ang) {
        if (r > 0.965) return scale(hex(0xa31b2a), 0.92 + 0.08 * Noise.perlin(ang * 20, 4));
        int membrane = mix(hex(0xf3dcae), hex(0xe6c48c), 0.5 + 0.5 * Noise.perlin(x * 14, y * 14));
        if (r > 0.89 + 0.015 * Noise.perlin(ang * 6, 8)) return membrane;
        if (r < 0.12 + 0.02 * Noise.perlin(ang * 5, 1)) return membrane;
        // Radial and concentric membranes divide the fruit into chambers.
        double seg = Math.PI * 2 / 6;
        double a = ang + 0.12 * Noise.perlin(r * 4, 2.5) + Math.PI * 2;
        double local = (a % seg) - seg / 2;
        double memDist = Math.abs(Math.sin(seg / 2 - Math.abs(local))) * r;
        if (memDist < 0.022 + 0.01 * Noise.perlin(r * 10, ang * 3)) return membrane;
        double ringR = 0.45 + 0.04 * Noise.perlin(ang * 3, 6);
        if (Math.abs(r - ringR) < 0.018) return membrane;

        // Arils: one Worley cell each.
        double s = 11;
        double[] cell = cell();
        Noise.worley(x * s, y * s, 31, cell);
        double gap = cell[1] - cell[0];
        if (gap < 0.07) return mix(hex(0x4e0812), membrane, 0.25);
        int c = mix(hex(0x9a0b26), hex(0xe2344f), cell[2]);
        double glow = 1 - Math.min(1, cell[0] * 1.1);
        c = scale(c, 0.68 + 0.5 * glow);
        // The pale seed inside each translucent aril.
        if (cell[0] < 0.16) c = mix(c, hex(0xf4c8c8), 0.22 * (1 - cell[0] / 0.16));
        // Glossy highlight toward the light (upper left).
        double hd = Math.hypot(x * s - (cell[3] - 0.17), y * s - (cell[4] - 0.21));
        if (hd < 0.13) c = lighten(c, 0.65 * (1 - hd / 0.13));
        c = scale(c, 0.85 + 0.15 * smoothstep(0.07, 0.2, gap));
        return c;
    }
}

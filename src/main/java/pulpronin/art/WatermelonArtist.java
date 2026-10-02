package pulpronin.art;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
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
 * Watermelon: pale green rind with dark, flame-edged stripes running pole to pole, a creamy "field spot",
 * and a juicy red cross-section with a white rind band and black teardrop seeds.
 */
final class WatermelonArtist extends FruitArtist {
    private static final int LIGHT = hex(0x8dbd4f);
    private static final int LIGHT2 = hex(0x6c9e3b);
    private static final int DARK = hex(0x1c461b);
    private static final int DARK2 = hex(0x2a6326);
    private static final int SPOT = hex(0xd9cf86);

    @Override
    public int skin(FruitKind k, double x, double y, double u, double v, double nz) {
        // Angle around the long (x) axis: stripes are meridians, so they bunch up toward the edges.
        double rho = Math.sqrt(Math.max(1e-4, 1 - u * u));
        double phi = Math.asin(Math.max(-1, Math.min(1, v / rho)));
        double w = phi + 0.13 * Noise.perlin(u * 3.0, phi * 1.3 + 4.0) + 0.05 * Noise.perlin(u * 9, phi * 5 + 1);
        double t = 0.5 + 0.5 * Math.cos(w * 16);
        double th = 0.40 + 0.17 * Noise.perlin(u * 17 + 3, phi * 10);
        double dark = smoothstep(th - 0.05, th + 0.05, t);

        int light = mix(LIGHT, LIGHT2, 0.5 + 0.5 * Noise.fbm(x * 0.05, y * 0.05, 3));
        int darkC = mix(DARK, DARK2, 0.5 + 0.5 * Noise.perlin(x * 0.08 + 7, y * 0.08));
        int c = mix(light, darkC, dark);
        c = scale(c, 0.94 + 0.08 * Noise.perlin(x * 0.9, y * 0.9));

        // The pale patch where the melon rested on the ground.
        double fs = Math.exp(-(sq(u + 0.25) / 0.09 + sq(v - 0.80) / 0.035))
                * (0.6 + 0.4 * Noise.fbm(x * 0.07, y * 0.07, 3));
        c = mix(c, SPOT, clamp01(fs * 1.4) * 0.7);
        return c;
    }

    @Override
    public void decorateSkin(GraphicsContext g, FruitKind k) {
        // Small dried stem at one pole and the blossom scar at the other.
        g.setLineCap(StrokeLineCap.ROUND);
        g.setStroke(Color.web("#5d4a24"));
        g.setLineWidth(3.2);
        g.beginPath();
        g.moveTo(k.rx - 3, -1);
        g.bezierCurveTo(k.rx + 3, -2, k.rx + 6, -7, k.rx + 9, -6);
        g.stroke();
        g.setStroke(Color.web("#8a7340"));
        g.setLineWidth(1.2);
        g.beginPath();
        g.moveTo(k.rx - 2, -2);
        g.bezierCurveTo(k.rx + 3, -3, k.rx + 5, -7, k.rx + 8, -7);
        g.stroke();
        g.setFill(Color.rgb(90, 75, 40, 0.55));
        g.fillOval(-k.rx + 1, -3, 5, 6);
    }

    @Override
    public int face(FruitKind k, double x, double y, double r, double ang) {
        double rr = r + 0.008 * Noise.perlin(ang * 8, 3.3);
        if (rr > 0.955) {
            return mix(DARK, LIGHT2, 0.25 + 0.3 * Noise.perlin(ang * 20, r * 5));
        }
        if (rr > 0.90) {
            double t = (rr - 0.90) / 0.055;
            return mix(hex(0xeef6d0), hex(0xa3d06c), t * t);
        }
        double fleshEdge = 0.855 + 0.02 * Noise.perlin(ang * 6, 1.7);
        if (rr > fleshEdge) {
            double t = (rr - fleshEdge) / (0.90 - fleshEdge);
            return mix(hex(0xf6a99c), hex(0xf4f6dc), smoothstep(0, 1, t));
        }
        double t = rr / fleshEdge;
        int flesh = mix(hex(0xd51c2b), hex(0xef3e45), t * t);
        flesh = mix(flesh, hex(0xf7837f), smoothstep(0.78, 1.0, t) * 0.55);
        // Crystalline sugar cells give the flesh its grainy sparkle.
        double[] c = cell();
        Noise.worley(x * 22, y * 22, 7, c);
        double edge = c[1] - c[0];
        flesh = scale(flesh, 0.92 + 0.1 * smoothstep(0.0, 0.3, edge) + 0.07 * (c[2] - 0.5));
        if (c[0] < 0.08 && c[2] > 0.78) flesh = lighten(flesh, 0.32);
        return flesh;
    }

    @Override
    public void decorateFace(GraphicsContext g, double R, FruitKind k) {
        Random rnd = new Random(42);
        int n = 14;
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + rnd.nextGaussian() * 0.08;
            double rad = R * (0.52 + rnd.nextGaussian() * 0.06);
            boolean pale = rnd.nextDouble() < 0.2;
            double len = R * (pale ? 0.06 : 0.088), wid = R * (pale ? 0.034 : 0.052);
            g.save();
            g.translate(Math.cos(a) * rad, Math.sin(a) * rad);
            g.rotate(Math.toDegrees(a + rnd.nextGaussian() * 0.15));
            g.setFill(Color.rgb(255, 170, 160, 0.25));
            g.fillOval(-len * 0.7, -wid * 0.95, len * 1.4, wid * 1.9);
            if (pale) {
                seed(g, len, wid, Color.web("#e9dcc0"), Color.web("#fff8e8"));
            } else {
                seed(g, len, wid, Color.web("#100805"), Color.web("#5a3420"));
            }
            g.restore();
        }
    }
}

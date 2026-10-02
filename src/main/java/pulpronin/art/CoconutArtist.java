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
import static pulpronin.util.MathUtil.smoothstep;

/**
 * Coconut: a hairy, fibrous brown husk with three "eyes", and a cross-section of dark shell, thin brown
 * testa, thick white meat and a glossy hollow in the middle.
 */
final class CoconutArtist extends FruitArtist {
    @Override
    public double shape(FruitKind k, double x, double y) {
        double u = x / k.rx, v = y / k.ry;
        double ang = Math.atan2(v, u);
        return Math.sqrt(u * u + v * v) + 0.03 * Noise.perlin(ang * 14, 0.5) + 0.015 * Noise.perlin(ang * 40, 3);
    }

    @Override
    public int skin(FruitKind k, double x, double y, double u, double v, double nz) {
        double su = lon(Math.max(-1, Math.min(1, u)), Math.max(-1, Math.min(1, v))) * k.rx;
        double sv = lat(Math.max(-1, Math.min(1, v))) * k.ry;
        // Fibres run from pole to pole: high frequency across, low frequency along.
        double fib = Noise.perlin(su * 1.1, sv * 0.1) * 0.55 + Noise.perlin(su * 2.6, sv * 0.25) * 0.3
                + Noise.perlin(su * 6, sv * 0.6) * 0.15;
        int c = mix(hex(0x3a2311), hex(0x936539), 0.5 + 0.6 * fib);
        c = scale(c, 0.85 + 0.25 * (0.5 + 0.5 * Noise.fbm(x * 0.04, y * 0.04, 3)));
        double h = Noise.hash((int) Math.floor(x * 1.7), (int) Math.floor(y * 1.7), 3);
        if (h > 0.96) c = mix(c, hex(0xb8915f), 0.5);
        // Three germination pores ("eyes").
        double[][] eyes = {{-6, -0.58}, {6, -0.58}, {0, -0.40}};
        for (double[] e : eyes) {
            double d = Math.hypot(x - e[0], y - e[1] * k.ry);
            c = mix(c, hex(0x170c05), Math.exp(-sq(d / 3.6)) * 0.9);
        }
        c = mix(c, hex(0xa98058), Math.pow(1 - nz, 3) * 0.3);
        return c;
    }

    @Override
    public void decorateSkin(GraphicsContext g, FruitKind k) {
        Random rnd = new Random(19);
        g.setLineCap(StrokeLineCap.ROUND);
        for (int i = 0; i < 90; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double rad = 0.8 + rnd.nextDouble() * 0.2;
            double x0 = Math.cos(a) * k.rx * rad, y0 = Math.sin(a) * k.ry * rad;
            double len = 4 + rnd.nextDouble() * 7;
            double da = a + rnd.nextGaussian() * 0.8;
            g.setStroke(Color.rgb(150 + rnd.nextInt(40), 110 + rnd.nextInt(30), 70, 0.35 + rnd.nextDouble() * 0.3));
            g.setLineWidth(0.5 + rnd.nextDouble() * 0.5);
            g.beginPath();
            g.moveTo(x0, y0);
            g.quadraticCurveTo(x0 + Math.cos(da) * len * 0.6 + rnd.nextGaussian(),
                    y0 + Math.sin(da) * len * 0.6 + rnd.nextGaussian(),
                    x0 + Math.cos(da + 0.4) * len, y0 + Math.sin(da + 0.4) * len);
            g.stroke();
        }
    }

    @Override
    public int face(FruitKind k, double x, double y, double r, double ang) {
        double rr = r + 0.01 * Noise.perlin(ang * 7, 2);
        if (rr > 0.93) {
            int c = mix(hex(0x2c190c), hex(0x5a3a1f), 0.5 + 0.5 * Noise.perlin(ang * 60, r * 8));
            return scale(c, 0.9 + 0.15 * smoothstep(0.93, 1.0, rr));
        }
        if (rr > 0.912) return hex(0x6e4a2a);
        if (rr > 0.74) {
            int c = mix(hex(0xece5d0), hex(0xfdfcf6), smoothstep(0.74, 0.86, rr));
            return scale(c, 0.98 + 0.03 * Noise.perlin(x * 30, y * 30));
        }
        // Hollow: concave, darker toward the centre, with a soft milky sheen.
        double t = rr / 0.74;
        int c = mix(hex(0xc7bfa8), hex(0xe7e2d3), t * t);
        double hl = Math.exp(-(sq((x + 0.25) / 0.25) + sq((y + 0.3) / 0.12)));
        return lighten(c, hl * 0.45);
    }
}

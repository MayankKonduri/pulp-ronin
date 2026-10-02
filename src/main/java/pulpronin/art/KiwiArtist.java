package pulpronin.art;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import pulpronin.gfx.Noise;

import java.util.Random;

import static pulpronin.gfx.Argb.hex;
import static pulpronin.gfx.Argb.lighten;
import static pulpronin.gfx.Argb.mix;
import static pulpronin.gfx.Argb.scale;
import static pulpronin.util.MathUtil.smoothstep;

/**
 * Kiwi: matte brown skin covered in fine fuzz that catches the light at the silhouette, and the classic
 * emerald cross-section with a creamy star-burst core ringed by tiny black seeds.
 */
final class KiwiArtist extends FruitArtist {
    @Override
    public int skin(FruitKind k, double x, double y, double u, double v, double nz) {
        double su = lon(Math.max(-1, Math.min(1, u)), Math.max(-1, Math.min(1, v))) * k.rx;
        double sv = lat(v) * k.ry;
        double fuzz = Noise.perlin(su * 0.25, sv * 1.1) * 0.45 + Noise.perlin(su * 0.9, sv * 2.6) * 0.35
                + Noise.perlin(su * 2.4, sv * 4.0) * 0.2;
        int c = mix(hex(0x5c4224), hex(0x9c7845), 0.5 + 0.5 * Noise.fbm(x * 0.05, y * 0.05, 3));
        c = scale(c, 0.84 + 0.26 * (0.5 + 0.5 * fuzz));
        // Individual hairs catching light.
        double h = Noise.hash((int) Math.floor(x * 2.2), (int) Math.floor(y * 2.2), 5);
        if (h > 0.965) c = mix(c, hex(0xc8a777), 0.45);
        else if (h < 0.03) c = scale(c, 0.8);
        // Fuzz scatters light at grazing angles: a soft bright rim.
        c = mix(c, hex(0xc4a577), Math.pow(1 - nz, 3) * 0.45);
        return c;
    }

    @Override
    public void decorateSkin(GraphicsContext g, FruitKind k) {
        g.setFill(Color.web("#3b2814"));
        g.fillOval(k.rx - 4.5, -2.5, 4.5, 5);
        g.setFill(Color.rgb(40, 28, 14, 0.6));
        g.fillOval(-k.rx + 0.5, -1.8, 3, 3.6);
    }

    @Override
    public int face(FruitKind k, double x, double y, double r, double ang) {
        if (r > 0.97) return scale(hex(0x7a5a33), 0.92 + 0.1 * Noise.perlin(ang * 25, 1.5));
        if (r > 0.94) return mix(hex(0x4c8524), hex(0x6a4d2a), (r - 0.94) / 0.03);
        double coreEdge = 0.235 + 0.035 * Noise.perlin(ang * 7, 2.2) + 0.015 * Noise.perlin(ang * 23, 5.1);
        if (r < coreEdge) {
            int core = mix(hex(0xf7f3d6), hex(0xe6eab4), r / coreEdge);
            double[] cell = cell();
            Noise.worley(x * 30, y * 30, 3, cell);
            return scale(core, 0.97 + 0.04 * cell[2]);
        }
        double t = (r - coreEdge) / (0.94 - coreEdge);
        int c = mix(hex(0xb2db62), hex(0x7cbf35), Math.pow(t, 0.6));
        c = mix(c, hex(0x5a9a29), smoothstep(0.7, 1.0, t));
        // Pale radial streaks fanning out from the core.
        double s = Noise.perlin(ang * 46, r * 2.0);
        if (s > 0.2) c = lighten(c, (s - 0.2) * 0.55 * (1 - t * 0.8));
        double s2 = Noise.perlin(ang * 90 + 3, r * 5);
        c = scale(c, 0.95 + 0.07 * s2);
        // The seed ring sits in slightly darker, translucent flesh.
        double ring = Math.exp(-sq((r - (coreEdge + 0.1)) / 0.07));
        c = scale(c, 1 - 0.12 * ring);
        return c;
    }

    @Override
    public void decorateFace(GraphicsContext g, double R, FruitKind k) {
        Random rnd = new Random(11);
        int n = 86;
        for (int i = 0; i < n; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double rad = R * (0.29 + rnd.nextDouble() * 0.11);
            g.save();
            g.translate(Math.cos(a) * rad, Math.sin(a) * rad);
            g.rotate(Math.toDegrees(a + rnd.nextGaussian() * 0.2));
            double len = R * (0.034 + rnd.nextDouble() * 0.012), wid = len * 0.42;
            g.setFill(Color.web("#120c06"));
            g.fillOval(-len / 2, -wid / 2, len, wid);
            g.setFill(Color.rgb(255, 255, 255, 0.25));
            g.fillOval(-len * 0.1, -wid * 0.35, len * 0.3, wid * 0.3);
            g.restore();
        }
    }
}

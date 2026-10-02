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
 * Oranges, lemons and limes share one painter with different palettes.
 * The peel is dimpled with oil-gland pores (cellular noise mapped onto the sphere); the cross-section has
 * peel, white pith, radial segments with fine juice vesicles and translucent membranes.
 */
final class CitrusArtist extends FruitArtist {
    private final int peel, peelDark, pith, flesh, fleshDeep, membrane;
    private final int segments, seeds;
    private final double nub, poreScale;
    private final Color calyx;

    private CitrusArtist(int peel, int peelDark, int pith, int flesh, int fleshDeep, int membrane,
                         int segments, int seeds, double nub, double poreScale, Color calyx) {
        this.peel = hex(peel);
        this.peelDark = hex(peelDark);
        this.pith = hex(pith);
        this.flesh = hex(flesh);
        this.fleshDeep = hex(fleshDeep);
        this.membrane = hex(membrane);
        this.segments = segments;
        this.seeds = seeds;
        this.nub = nub;
        this.poreScale = poreScale;
        this.calyx = calyx;
    }

    static CitrusArtist orange() {
        return new CitrusArtist(0xf7901e, 0xd9620c, 0xfff1d2, 0xffa62a, 0xf27d0c, 0xfff0d0,
                11, 2, 0, 0.62, Color.web("#5f6b25"));
    }

    static CitrusArtist lemon() {
        return new CitrusArtist(0xf8dc35, 0xd9b417, 0xfffbe6, 0xfbea7a, 0xf0d23e, 0xfffae0,
                9, 3, 0.16, 0.75, Color.web("#7a8a2a"));
    }

    static CitrusArtist lime() {
        return new CitrusArtist(0x6fbf2a, 0x3f8c17, 0xf1f8d8, 0xc6e66a, 0x9ccc3c, 0xf3fbe0,
                10, 0, 0.05, 0.85, Color.web("#4d5a1d"));
    }

    @Override
    public double shape(FruitKind k, double x, double y) {
        // Lemons (and slightly limes) have pointed nubs at both ends of the long axis.
        double rxEff = k.rx * (1 + nub * Math.exp(-sq(y / (k.ry * 0.22))));
        double u = x / rxEff, v = y / k.ry;
        return Math.sqrt(u * u + v * v);
    }

    @Override
    public double padding() {
        return 16 + nub * 40;
    }

    @Override
    public int skin(FruitKind k, double x, double y, double u, double v, double nz) {
        int c = mix(peelDark, peel, 0.55 + 0.45 * Noise.fbm(x * 0.04, y * 0.04, 3));
        // Pores: cellular noise sampled in surface coordinates so they foreshorten toward the rim.
        double su = lon(Math.max(-1, Math.min(1, u)), Math.max(-1, Math.min(1, v))) * k.rx;
        double sv = lat(v) * k.ry;
        double[] cell = cell();
        Noise.worley(su * poreScale, sv * poreScale, 11, cell);
        double pit = 1 - smoothstep(0.0, 0.42, cell[0]);
        c = scale(c, 1 - 0.15 * pit + 0.04 * smoothstep(0.55, 0.8, cell[0]));
        c = scale(c, 0.97 + 0.05 * Noise.perlin(x * 1.3, y * 1.3));
        // A greener tinge near the stem end and nubs.
        if (nub > 0.1) {
            double tip = smoothstep(0.75, 1.05, Math.abs(u));
            c = mix(c, hex(0xc9c330), tip * 0.35);
        }
        return c;
    }

    @Override
    public void decorateSkin(GraphicsContext g, FruitKind k) {
        if (nub > 0.1) {
            // Lemon: small stem point at the left nub.
            double tipX = -k.rx * (1 + nub) + 1.5;
            g.setFill(calyx);
            g.fillOval(tipX - 2, -2.2, 5, 4.4);
            g.setFill(Color.rgb(255, 255, 220, 0.4));
            g.fillOval(tipX - 1, -1.6, 2, 1.6);
            return;
        }
        // Orange / lime: a small star-shaped calyx at the top, foreshortened.
        double cy = -k.ry * 0.93;
        g.setFill(Color.rgb(60, 40, 10, 0.35));
        g.fillOval(-6, cy - 2.5, 12, 6);
        g.setFill(calyx);
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 2 / 5 - Math.PI / 2;
            double px = Math.cos(a) * 5.5, py = Math.sin(a) * 2.6;
            g.beginPath();
            g.moveTo(px, cy + py);
            g.lineTo(Math.cos(a + 0.6) * 1.8, cy + Math.sin(a + 0.6) * 0.9);
            g.lineTo(Math.cos(a - 0.6) * 1.8, cy + Math.sin(a - 0.6) * 0.9);
            g.closePath();
            g.fill();
        }
        g.setFill(Color.web("#3c3214"));
        g.fillOval(-1.6, cy - 1.2, 3.2, 2.4);
    }

    @Override
    public int face(FruitKind k, double x, double y, double r, double ang) {
        double rr = r + 0.006 * Noise.perlin(ang * 9, 7.7);
        if (rr > 0.965) {
            return scale(mix(peelDark, peel, 0.6), 0.95 + 0.05 * Noise.perlin(ang * 30, 1));
        }
        double pithEdge = 0.895 + 0.012 * Noise.perlin(ang * 5, 3.1);
        if (rr > pithEdge) {
            double t = (rr - pithEdge) / (0.965 - pithEdge);
            int p = mix(pith, scale(pith, 0.96), 0.5 + 0.5 * Noise.perlin(x * 25, y * 25));
            return mix(p, mix(pith, peel, 0.35), smoothstep(0.6, 1.0, t));
        }
        double coreR = 0.075 + 0.02 * Noise.perlin(ang * 4, 9.1);
        if (r < coreR) {
            return mix(pith, membrane, 0.4);
        }
        double seg = Math.PI * 2 / segments;
        double a = ang + 0.05 * Noise.perlin(r * 3, ang * 2) + Math.PI * 2;
        int segIndex = (int) Math.floor(a / seg);
        double local = (a - segIndex * seg) - seg / 2;
        double memDist = Math.abs(Math.sin(seg / 2 - Math.abs(local))) * r;
        double memW = 0.009 + 0.010 * r;
        if (memDist < memW) {
            return mix(membrane, flesh, 0.25);
        }
        // Juice vesicles: noise stretched along the radius gives long glistening teardrop cells.
        double arc = local * r;
        double v1 = Noise.perlin(r * 9 + segIndex * 3.7, arc * 60);
        double v2 = Noise.perlin(r * 20 + 5 + segIndex, arc * 110);
        int c = mix(fleshDeep, flesh, 0.5 + 0.55 * v1);
        if (v2 > 0.45) c = lighten(c, (v2 - 0.45) * 0.9);
        // Darker, deeper colour close to the membranes and the pith gives the segments volume.
        c = scale(c, 0.86 + 0.14 * smoothstep(memW, memW + 0.06, memDist));
        c = scale(c, 0.93 + 0.07 * smoothstep(pithEdge, pithEdge - 0.1, r));
        return c;
    }

    @Override
    public void decorateFace(GraphicsContext g, double R, FruitKind k) {
        if (seeds <= 0) return;
        Random rnd = new Random(7);
        double seg = Math.PI * 2 / segments;
        for (int i = 0; i < seeds; i++) {
            int s = rnd.nextInt(segments);
            double a = s * seg + seg / 2;
            double rad = R * (0.22 + rnd.nextDouble() * 0.1);
            g.save();
            g.translate(Math.cos(a) * rad, Math.sin(a) * rad);
            g.rotate(Math.toDegrees(a));
            seed(g, R * 0.11, R * 0.055, Color.web("#e6d9a8"), Color.web("#fffbe8"));
            g.restore();
        }
    }
}

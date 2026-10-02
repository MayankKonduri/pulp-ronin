package pulpronin.art;

import pulpronin.gfx.Argb;
import pulpronin.gfx.Noise;
import pulpronin.gfx.Pixmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

import static pulpronin.util.MathUtil.smoothstep;

/**
 * Generates juice-splatter stain shapes. Each shape is a "metaball" field: a cluster of blobs in the centre,
 * streaks of shrinking droplets flung outward, and scattered satellite drops. The field is thresholded with a
 * noisy edge, and the area just inside the edge is kept as a separate "ring" mask, because drying juice
 * leaves a darker rim (the coffee-ring effect).
 */
public final class SplatArt {
    public static final int SIZE = 256;

    /** A colourless splat shape: coverage plus rim intensity, both 0..1 per pixel. */
    public static final class Mask {
        final float[] alpha;
        final float[] ring;

        Mask(float[] alpha, float[] ring) {
            this.alpha = alpha;
            this.ring = ring;
        }
    }

    private SplatArt() {
    }

    public static Mask[] masks(int count, long seed) {
        Mask[] out = new Mask[count];
        for (int i = 0; i < count; i++) out[i] = mask(seed + i * 7919L);
        return out;
    }

    private static Mask mask(long seed) {
        Random r = new Random(seed);
        List<double[]> blobs = new ArrayList<>();
        int core = 6 + r.nextInt(4);
        for (int i = 0; i < core; i++) {
            blobs.add(new double[]{r.nextGaussian() * 0.16, r.nextGaussian() * 0.13, 0.09 + r.nextDouble() * 0.12});
        }
        // Streaks of juice flung outward: chains of shrinking drops that break up toward the end.
        int rays = 7 + r.nextInt(7);
        for (int i = 0; i < rays; i++) {
            double ang = r.nextDouble() * Math.PI * 2;
            double len = 0.3 + r.nextDouble() * 0.55;
            int steps = 7 + r.nextInt(6);
            for (int s = 0; s < steps; s++) {
                double t = s / (double) steps;
                if (t > 0.6 && r.nextDouble() < 0.35) continue;
                double d = 0.2 + len * t;
                double jitter = r.nextGaussian() * 0.015;
                blobs.add(new double[]{Math.cos(ang) * d - Math.sin(ang) * jitter, Math.sin(ang) * d + Math.cos(ang) * jitter,
                        0.085 * (1 - t) + 0.014});
            }
        }
        int sats = 18 + r.nextInt(16);
        for (int i = 0; i < sats; i++) {
            double ang = r.nextDouble() * Math.PI * 2;
            double d = 0.35 + Math.pow(r.nextDouble(), 0.7) * 0.55;
            blobs.add(new double[]{Math.cos(ang) * d, Math.sin(ang) * d, (0.012 + r.nextDouble() * 0.045) * (1.1 - d * 0.5)});
        }
        double[][] b = blobs.toArray(new double[0][]);
        double off = r.nextDouble() * 100;
        float[] alpha = new float[SIZE * SIZE];
        float[] ring = new float[SIZE * SIZE];
        IntStream.range(0, SIZE).parallel().forEach(py -> {
            for (int px = 0; px < SIZE; px++) {
                double x = (px + 0.5) / SIZE * 2 - 1, y = (py + 0.5) / SIZE * 2 - 1;
                // Compact-support kernel: each drop only influences its close neighbourhood, so streaks and
                // satellites keep their shape while touching drops still merge smoothly.
                double f = 0;
                for (double[] bl : b) {
                    double dx = x - bl[0], dy = y - bl[1];
                    double inf = bl[2] * 1.9;
                    double q = (dx * dx + dy * dy) / (inf * inf);
                    if (q < 1) {
                        double k = 1 - q;
                        f += k * k * k;
                    }
                }
                f *= 1 + 0.25 * Noise.perlin(x * 7 + off, y * 7 - off);
                double border = smoothstep(1.0, 0.9, Math.max(Math.abs(x), Math.abs(y)));
                double a = smoothstep(0.30, 0.40, f) * border;
                alpha[py * SIZE + px] = (float) a;
                ring[py * SIZE + px] = (float) (a * (1 - smoothstep(0.40, 0.95, f)));
            }
        });
        return new Mask(alpha, ring);
    }

    /**
     * Tints a mask with a juice colour. {@code strength} scales the overall opacity.
     * Juice soaks into wood, so stains are darker and more saturated than the juice itself, translucent in the
     * middle and strongest at the dried rim. Nearly colourless juices (coconut water) just darken the wood.
     */
    public static Pixmap colorize(Mask m, int juice, double strength) {
        boolean pale = Math.min(Argb.r(juice), Math.min(Argb.g(juice), Argb.b(juice))) > 190;
        int base = pale ? Argb.hex(0x4a2c14) : Argb.mix(juice, Argb.scale(juice, 0.55), 0.3);
        double str = pale ? strength * 0.75 : strength;
        int dark = Argb.scale(base, 0.6);
        return Pixmap.render(SIZE, SIZE, (px, py) -> {
            int i = py * SIZE + px;
            double a = m.alpha[i];
            if (a <= 0.002) return 0;
            double rg = m.ring[i];
            double mottle = 0.75 + 0.25 * Noise.fbm(px * 0.045, py * 0.045, 3) + 0.1 * Noise.perlin(px * 0.25, py * 0.25);
            int c = Argb.mix(base, dark, Math.min(1, rg * 0.9));
            return Argb.withAlpha(c, Math.min(1, a * (0.34 + 0.5 * rg) * mottle * str));
        });
    }
}

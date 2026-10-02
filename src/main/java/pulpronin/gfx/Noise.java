package pulpronin.gfx;

import java.util.Random;

/**
 * Procedural noise functions used to synthesise every texture in the game.
 *
 * <ul>
 *   <li>{@link #perlin} - smooth gradient noise, the base of wood grain, peel mottling and fuzz.</li>
 *   <li>{@link #fbm} - several octaves of Perlin noise layered for natural looking variation.</li>
 *   <li>{@link #ridged} - folded noise that produces sharp crests (frost, wrinkles).</li>
 *   <li>{@link #worley} - cellular noise: orange-peel pores, pomegranate arils, cracked metal.</li>
 * </ul>
 * All functions are pure and thread-safe so textures can be generated in parallel.
 */
public final class Noise {
    private static final int[] PERM = new int[512];

    static {
        int[] p = new int[256];
        for (int i = 0; i < 256; i++) p[i] = i;
        Random r = new Random(0x5EED_F00DL);
        for (int i = 255; i > 0; i--) {
            int j = r.nextInt(i + 1);
            int t = p[i];
            p[i] = p[j];
            p[j] = t;
        }
        for (int i = 0; i < 512; i++) PERM[i] = p[i & 255];
    }

    private Noise() {
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static double grad(int h, double x, double y) {
        switch (h & 7) {
            case 0: return x + y;
            case 1: return -x + y;
            case 2: return x - y;
            case 3: return -x - y;
            case 4: return x;
            case 5: return -x;
            case 6: return y;
            default: return -y;
        }
    }

    /** Classic 2D gradient noise in roughly [-1, 1]. */
    public static double perlin(double x, double y) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double xf = x - xi, yf = y - yi;
        int X = xi & 255, Y = yi & 255;
        double u = fade(xf), v = fade(yf);
        int aa = PERM[PERM[X] + Y], ab = PERM[PERM[X] + Y + 1];
        int ba = PERM[PERM[X + 1] + Y], bb = PERM[PERM[X + 1] + Y + 1];
        double x1 = grad(aa, xf, yf) + u * (grad(ba, xf - 1, yf) - grad(aa, xf, yf));
        double x2 = grad(ab, xf, yf - 1) + u * (grad(bb, xf - 1, yf - 1) - grad(ab, xf, yf - 1));
        return x1 + v * (x2 - x1);
    }

    /** Fractal Brownian motion: octaves of Perlin noise, each twice the frequency and half the weight. */
    public static double fbm(double x, double y, int octaves) {
        double sum = 0, amp = 0.5, norm = 0, f = 1;
        for (int i = 0; i < octaves; i++) {
            sum += amp * perlin(x * f + i * 17.13, y * f - i * 9.71);
            norm += amp;
            amp *= 0.5;
            f *= 2.03;
        }
        return sum / norm;
    }

    /** Ridged multifractal noise in [0, 1]: bright thin crests where Perlin noise crosses zero. */
    public static double ridged(double x, double y, int octaves) {
        double sum = 0, amp = 0.5, norm = 0, f = 1;
        for (int i = 0; i < octaves; i++) {
            double n = 1 - Math.abs(perlin(x * f + i * 31.7, y * f + i * 5.3));
            sum += amp * n * n;
            norm += amp;
            amp *= 0.5;
            f *= 2.1;
        }
        return sum / norm;
    }

    /** Integer hash to [0, 1). */
    public static double hash(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0x7fffffff) / (double) 0x80000000L;
    }

    /**
     * Cellular (Worley) noise. Writes into {@code out}:
     * [0] distance to nearest feature point (F1), [1] distance to second nearest (F2),
     * [2] a random id in [0,1) for the nearest cell, [3],[4] the nearest feature point position.
     */
    public static void worley(double x, double y, int seed, double[] out) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double f1 = 9, f2 = 9, id = 0, px = 0, py = 0;
        for (int j = -1; j <= 1; j++) {
            for (int i = -1; i <= 1; i++) {
                int cx = xi + i, cy = yi + j;
                double fx = cx + hash(cx, cy, seed);
                double fy = cy + hash(cx, cy, seed + 101);
                double dx = fx - x, dy = fy - y;
                double d = Math.sqrt(dx * dx + dy * dy);
                if (d < f1) {
                    f2 = f1;
                    f1 = d;
                    id = hash(cx, cy, seed + 202);
                    px = fx;
                    py = fy;
                } else if (d < f2) {
                    f2 = d;
                }
            }
        }
        out[0] = f1;
        out[1] = f2;
        out[2] = id;
        out[3] = px;
        out[4] = py;
    }
}

package pulpronin.util;

import java.util.List;
import java.util.SplittableRandom;

/**
 * Convenience wrapper around a fast random generator for gameplay randomness.
 * All gameplay code runs on the JavaFX thread, so a single shared instance is safe.
 */
public final class Rng {
    private static SplittableRandom random = new SplittableRandom();

    private Rng() {
    }

    /** Re-seeds the generator (used by the developer capture mode for repeatable runs). */
    public static void seed(long seed) {
        random = new SplittableRandom(seed);
    }

    public static double next() {
        return random.nextDouble();
    }

    public static double range(double lo, double hi) {
        return lo + (hi - lo) * random.nextDouble();
    }

    public static int range(int lo, int hiInclusive) {
        return lo + random.nextInt(hiInclusive - lo + 1);
    }

    public static boolean chance(double p) {
        return random.nextDouble() < p;
    }

    public static double sign() {
        return random.nextBoolean() ? 1 : -1;
    }

    /** Approximately normal distribution (sum of uniforms), cheap and good enough for effects. */
    public static double gauss() {
        return (random.nextDouble() + random.nextDouble() + random.nextDouble() - 1.5) * 1.15;
    }

    public static <T> T pick(List<T> items) {
        return items.get(random.nextInt(items.size()));
    }

    @SafeVarargs
    public static <T> T pick(T... items) {
        return items[random.nextInt(items.length)];
    }
}

package pulpronin.util;

/**
 * Small collection of numeric helpers used everywhere: clamping, interpolation,
 * easing curves and a few geometry routines.
 */
public final class MathUtil {
    public static final double TAU = Math.PI * 2.0;

    private MathUtil() {
    }

    public static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    public static int clamp(int v, int lo, int hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    public static double clamp01(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    public static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** Inverse of lerp: where does v sit between a and b (unclamped). */
    public static double invLerp(double a, double b, double v) {
        return (v - a) / (b - a);
    }

    /** Hermite smoothstep between two edges, the workhorse of soft procedural masks. */
    public static double smoothstep(double e0, double e1, double x) {
        double t = clamp01((x - e0) / (e1 - e0));
        return t * t * (3 - 2 * t);
    }

    public static double easeOutCubic(double t) {
        t = clamp01(t);
        double u = 1 - t;
        return 1 - u * u * u;
    }

    public static double easeInCubic(double t) {
        t = clamp01(t);
        return t * t * t;
    }

    public static double easeInOutSine(double t) {
        t = clamp01(t);
        return -(Math.cos(Math.PI * t) - 1) / 2;
    }

    /** Overshoots slightly then settles: used for "pop" animations of text and icons. */
    public static double easeOutBack(double t) {
        t = clamp01(t);
        double c1 = 1.70158, c3 = c1 + 1;
        double u = t - 1;
        return 1 + c3 * u * u * u + c1 * u * u;
    }

    /** Classic bouncing-ball easing used by the title letters dropping in. */
    public static double easeOutBounce(double t) {
        t = clamp01(t);
        double n1 = 7.5625, d1 = 2.75;
        if (t < 1 / d1) {
            return n1 * t * t;
        } else if (t < 2 / d1) {
            t -= 1.5 / d1;
            return n1 * t * t + 0.75;
        } else if (t < 2.5 / d1) {
            t -= 2.25 / d1;
            return n1 * t * t + 0.9375;
        } else {
            t -= 2.625 / d1;
            return n1 * t * t + 0.984375;
        }
    }

    /** Frame-rate independent exponential approach of current toward target. */
    public static double approach(double current, double target, double rate, double dt) {
        return target + (current - target) * Math.exp(-rate * dt);
    }

    /** Wraps an angle into the range (-PI, PI]. */
    public static double wrapAngle(double a) {
        a %= TAU;
        if (a <= -Math.PI) a += TAU;
        if (a > Math.PI) a -= TAU;
        return a;
    }

    /**
     * Distance from point (px,py) to the segment (ax,ay)-(bx,by).
     * Used to test whether a blade stroke passes through a fruit.
     */
    public static double distPointSegment(double px, double py, double ax, double ay, double bx, double by) {
        double dx = bx - ax, dy = by - ay;
        double len2 = dx * dx + dy * dy;
        double t = len2 > 1e-9 ? clamp01(((px - ax) * dx + (py - ay) * dy) / len2) : 0;
        double cx = ax + dx * t - px, cy = ay + dy * t - py;
        return Math.sqrt(cx * cx + cy * cy);
    }

    /** Radius of an axis-aligned ellipse (rx, ry) in the direction of the given angle. */
    public static double ellipseRadius(double rx, double ry, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle);
        return 1.0 / Math.sqrt(c * c / (rx * rx) + s * s / (ry * ry));
    }
}

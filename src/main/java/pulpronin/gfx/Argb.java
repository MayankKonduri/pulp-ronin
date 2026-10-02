package pulpronin.gfx;

import javafx.scene.paint.Color;

/**
 * Helpers for packed 32-bit ARGB colours (0xAARRGGBB) used by the pixel-level texture painters.
 * Working with plain ints keeps the per-pixel loops fast and allocation free.
 */
public final class Argb {
    private Argb() {
    }

    public static int rgb(int r, int g, int b) {
        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    public static int argb(int a, int r, int g, int b) {
        return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    /** Opaque colour from 0xRRGGBB. */
    public static int hex(int rgb) {
        return 0xFF000000 | rgb;
    }

    public static int a(int c) {
        return (c >>> 24) & 0xFF;
    }

    public static int r(int c) {
        return (c >> 16) & 0xFF;
    }

    public static int g(int c) {
        return (c >> 8) & 0xFF;
    }

    public static int b(int c) {
        return c & 0xFF;
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    /** Linear blend of two colours (including alpha). */
    public static int mix(int c1, int c2, double t) {
        if (t <= 0) return c1;
        if (t >= 1) return c2;
        int a = (int) (a(c1) + (a(c2) - a(c1)) * t + 0.5);
        int r = (int) (r(c1) + (r(c2) - r(c1)) * t + 0.5);
        int g = (int) (g(c1) + (g(c2) - g(c1)) * t + 0.5);
        int b = (int) (b(c1) + (b(c2) - b(c1)) * t + 0.5);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Multiplies the RGB channels by f (keeps alpha). f > 1 brightens. */
    public static int scale(int c, double f) {
        return argb(a(c), (int) (r(c) * f + 0.5), (int) (g(c) * f + 0.5), (int) (b(c) * f + 0.5));
    }

    /** Moves the colour toward white by t (0..1). */
    public static int lighten(int c, double t) {
        return mix(c, (c & 0xFF000000) | 0xFFFFFF, t);
    }

    public static int withAlpha(int c, double alpha) {
        return (clamp((int) (alpha * 255 + 0.5)) << 24) | (c & 0x00FFFFFF);
    }

    /** Converts a straight-alpha colour to premultiplied form. */
    public static int premultiply(int c) {
        int a = a(c);
        if (a == 255) return c;
        if (a == 0) return 0;
        int r = (r(c) * a + 127) / 255, g = (g(c) * a + 127) / 255, b = (b(c) * a + 127) / 255;
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static Color toColor(int c) {
        return Color.rgb(r(c), g(c), b(c), a(c) / 255.0);
    }

    public static int fromColor(Color c) {
        return argb((int) Math.round(c.getOpacity() * 255), (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255), (int) Math.round(c.getBlue() * 255));
    }
}

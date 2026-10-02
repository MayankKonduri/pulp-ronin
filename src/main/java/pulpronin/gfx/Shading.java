package pulpronin.gfx;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

/**
 * Real-time lighting applied on top of the pre-rendered sprites every frame.
 *
 * <p>Sprites only contain rotation-independent shading. Because objects spin, the directional part of the
 * lighting (a lit side, a shadowed side and a glossy specular highlight) is painted live with gradients, so it
 * always matches the fixed lantern light no matter how a fruit is rotated.
 */
public final class Shading {
    private static final RadialGradient[] SPEC = new RadialGradient[101];
    private static final RadialGradient[] SHADOW = new RadialGradient[101];

    private Shading() {
    }

    /**
     * Gradient that darkens the side of a round object facing away from the light.
     * Coordinates are in the object's local frame; (lx, ly) is the light direction in that frame.
     */
    public static RadialGradient shade(double lx, double ly, double radius, double strength) {
        return new RadialGradient(0, 0, lx * 0.38 * radius, ly * 0.38 * radius, radius * 1.45, false,
                CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 244, 224, Math.min(1, 0.12 * strength))),
                new Stop(0.42, Color.rgb(0, 0, 0, 0)),
                new Stop(0.72, Color.rgb(18, 7, 0, Math.min(1, 0.30 * strength))),
                new Stop(1, Color.rgb(8, 3, 0, Math.min(1, 0.64 * strength))));
    }

    /** White radial falloff, proportional to the filled shape's bounds (cached by alpha). */
    public static RadialGradient glossy(double alpha) {
        int i = (int) Math.round(Math.max(0, Math.min(1, alpha)) * 100);
        RadialGradient g = SPEC[i];
        if (g == null) {
            double a = i / 100.0;
            g = new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(255, 255, 255, a)),
                    new Stop(0.35, Color.rgb(255, 255, 255, a * 0.55)),
                    new Stop(1, Color.rgb(255, 255, 255, 0)));
            SPEC[i] = g;
        }
        return g;
    }

    /** Soft black radial falloff for drop shadows (cached by alpha). */
    public static RadialGradient softShadow(double alpha) {
        int i = (int) Math.round(Math.max(0, Math.min(1, alpha)) * 100);
        RadialGradient g = SHADOW[i];
        if (g == null) {
            double a = i / 100.0;
            g = new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(20, 8, 0, a)),
                    new Stop(0.55, Color.rgb(20, 8, 0, a * 0.7)),
                    new Stop(1, Color.rgb(20, 8, 0, 0)));
            SHADOW[i] = g;
        }
        return g;
    }

    /**
     * Paints a broad sheen plus a sharp hotspot toward the light. Drawn in screen orientation (not rotated
     * with the object) so highlights stay put while the fruit spins underneath them.
     */
    public static void specular(GraphicsContext gc, View v, double x, double y, double r,
                                double hotAlpha, double hotSize, double sheenAlpha) {
        double ang = Math.atan2(View.LIGHT_Y, View.LIGHT_X) + Math.PI / 2;
        if (sheenAlpha > 0.01) {
            v.local(gc, x + View.LIGHT_X * 0.30 * r, y + View.LIGHT_Y * 0.30 * r, ang);
            gc.setFill(glossy(sheenAlpha));
            double a = r * 1.0, b = r * 0.62;
            gc.fillOval(-a, -b, a * 2, b * 2);
        }
        if (hotAlpha > 0.01) {
            v.local(gc, x + View.LIGHT_X * 0.47 * r, y + View.LIGHT_Y * 0.47 * r, ang);
            gc.setFill(glossy(hotAlpha));
            double a = r * hotSize, b = a * 0.58;
            gc.fillOval(-a, -b, a * 2, b * 2);
        }
    }
}

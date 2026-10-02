package pulpronin.gfx;

import javafx.scene.canvas.GraphicsContext;

/**
 * Maps the game's fixed logical resolution (1280 x 720) onto the real canvas, which may be any size
 * (window resizing, full screen, HiDPI). The game is letter-boxed so it always keeps its aspect ratio.
 *
 * <p>It also owns the camera-shake offset and builds the affine transforms used to draw rotated sprites.
 * Setting the full transform matrix directly is much cheaper than save()/translate()/rotate()/restore()
 * for the hundreds of particles drawn each frame.
 */
public final class View {
    public static final double W = 1280;
    public static final double H = 720;

    /** Direction the lantern light comes from (normalised, pointing from the object toward the light). */
    public static final double LIGHT_X = -0.48;
    public static final double LIGHT_Y = -0.877;
    /** Offset of the soft drop shadows that flying objects cast on the board. */
    public static final double SHADOW_DX = 10;
    public static final double SHADOW_DY = 18;

    private double scale = 1, offX, offY;
    private double shakeX, shakeY;
    private boolean shaken = true;

    /** Recomputes scale and letterbox offsets for a canvas of the given pixel size. */
    public void fit(double canvasW, double canvasH) {
        scale = Math.min(canvasW / W, canvasH / H);
        offX = (canvasW - W * scale) / 2;
        offY = (canvasH - H * scale) / 2;
    }

    public void setShake(double sx, double sy) {
        shakeX = sx;
        shakeY = sy;
    }

    public double scale() {
        return scale;
    }

    /** Whether subsequent local() calls include the camera shake (HUD drawing turns it off). */
    public void useShake(boolean on) {
        shaken = on;
    }

    private double bx() {
        return offX + (shaken ? shakeX * scale : 0);
    }

    private double by() {
        return offY + (shaken ? shakeY * scale : 0);
    }

    /** Plain logical-to-canvas transform (no rotation). */
    public void base(GraphicsContext gc) {
        gc.setTransform(scale, 0, 0, scale, bx(), by());
    }

    /** Transform whose origin is (x, y) in logical space, rotated by angle (radians). */
    public void local(GraphicsContext gc, double x, double y, double angle) {
        double c = Math.cos(angle) * scale, s = Math.sin(angle) * scale;
        gc.setTransform(c, s, -s, c, scale * x + bx(), scale * y + by());
    }

    /** Same as {@link #local(GraphicsContext, double, double, double)} plus a local non-uniform scale. */
    public void local(GraphicsContext gc, double x, double y, double angle, double sx, double sy) {
        double c = Math.cos(angle) * scale, s = Math.sin(angle) * scale;
        gc.setTransform(c * sx, s * sx, -s * sy, c * sy, scale * x + bx(), scale * y + by());
    }

    /** Canvas pixel coordinate to logical coordinate (ignores shake, as input should). */
    public double toLogicalX(double canvasX) {
        return (canvasX - offX) / scale;
    }

    public double toLogicalY(double canvasY) {
        return (canvasY - offY) / scale;
    }

    /** Rotates the global light direction into an object's local frame (needed for per-object shading). */
    public static double lightLocalX(double angle) {
        double c = Math.cos(-angle), s = Math.sin(-angle);
        return c * LIGHT_X - s * LIGHT_Y;
    }

    public static double lightLocalY(double angle) {
        double c = Math.cos(-angle), s = Math.sin(-angle);
        return s * LIGHT_X + c * LIGHT_Y;
    }
}

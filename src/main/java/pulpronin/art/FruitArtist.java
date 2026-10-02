package pulpronin.art;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

/**
 * Base class for the procedural painters that give each fruit its look.
 *
 * <p>Painting happens in two passes when the game starts:
 * <ol>
 *   <li><b>Pixel pass</b> (multi-threaded): {@link #skin} and {@link #face} return the colour of each pixel,
 *       built from noise functions. This is where stripes, dimples, fuzz, seeds-in-flesh etc. come from.</li>
 *   <li><b>Vector pass</b> (JavaFX thread): {@link #decorateSkin} and {@link #decorateFace} draw crisp
 *       details such as stems, leaves, crowns and seeds with the Canvas API.</li>
 * </ol>
 * Lighting that depends on the fruit's rotation (shadow side and specular highlight) is NOT baked in here;
 * it is applied every frame so the light always comes from the same direction while the fruit spins.
 */
public abstract class FruitArtist {
    private static final ThreadLocal<double[]> CELL = ThreadLocal.withInitial(() -> new double[5]);

    /** Scratch array for {@link pulpronin.gfx.Noise#worley}, one per thread. */
    protected static double[] cell() {
        return CELL.get();
    }

    /**
     * Normalised "distance" of a point from the fruit centre: below 1 is inside the silhouette.
     * The default is a plain ellipse; artists override it for nubs, dimples or hairy edges.
     */
    public double shape(FruitKind k, double x, double y) {
        double u = x / k.rx, v = y / k.ry;
        return Math.sqrt(u * u + v * v);
    }

    /**
     * Colour of the skin at (x, y) in logical pixels relative to the fruit centre.
     *
     * @param u  x / rx (about -1..1)
     * @param v  y / ry (about -1..1)
     * @param nz how much the surface faces the viewer (1 at the centre, 0 at the silhouette)
     */
    public abstract int skin(FruitKind k, double x, double y, double u, double v, double nz);

    /** Crisp vector details on the whole fruit, drawn in logical units with the origin at the centre. */
    public void decorateSkin(GraphicsContext g, FruitKind k) {
    }

    /**
     * Colour of the cut face. The face is authored on a unit disc: x, y in -1..1, r = distance from the
     * centre, ang = polar angle. It gets stretched to the real cross-section when drawn.
     */
    public abstract int face(FruitKind k, double x, double y, double r, double ang);

    /** Vector details on the cut face (seeds...). Origin at the face centre; R = face radius in pixels. */
    public void decorateFace(GraphicsContext g, double R, FruitKind k) {
    }

    /** Extra room around the body needed for stems, leaves and crowns (logical pixels). */
    public double padding() {
        return 16;
    }

    // ------------------------------------------------------------------------------------------------
    // Helpers shared by the artists
    // ------------------------------------------------------------------------------------------------

    protected static double sq(double v) {
        return v * v;
    }

    /** Longitude on a sphere seen from the front, so textures compress realistically near the edge. */
    protected static double lon(double u, double v) {
        double rho = Math.sqrt(Math.max(1e-4, 1 - v * v));
        return Math.asin(Math.max(-1, Math.min(1, u / rho)));
    }

    /** Latitude on a sphere seen from the front. */
    protected static double lat(double v) {
        return Math.asin(Math.max(-1, Math.min(1, v)));
    }

    /** Draws a glossy teardrop seed pointing toward -x of the current transform. */
    protected static void seed(GraphicsContext g, double len, double wid, Color dark, Color light) {
        g.setFill(new RadialGradient(0, 0, len * 0.1, -wid * 0.15, len * 0.6, false, CycleMethod.NO_CYCLE,
                new Stop(0, light), new Stop(1, dark)));
        g.beginPath();
        g.moveTo(-len / 2, 0);
        g.bezierCurveTo(-len * 0.1, -wid * 0.62, len * 0.5, -wid * 0.58, len * 0.5, 0);
        g.bezierCurveTo(len * 0.5, wid * 0.58, -len * 0.1, wid * 0.62, -len / 2, 0);
        g.closePath();
        g.fill();
        g.setFill(Color.rgb(255, 255, 255, 0.35));
        g.fillOval(len * 0.05, -wid * 0.32, len * 0.22, wid * 0.22);
    }
}

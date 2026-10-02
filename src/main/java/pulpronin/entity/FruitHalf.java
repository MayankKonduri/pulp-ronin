package pulpronin.entity;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.RadialGradient;
import pulpronin.art.FruitKind;
import pulpronin.art.FruitSprites;
import pulpronin.gfx.Shading;
import pulpronin.gfx.View;
import pulpronin.util.MathUtil;
import pulpronin.util.Rng;

/**
 * One half of a sliced fruit, tumbling away from the cut.
 *
 * <h2>Geometry</h2>
 * Each half has its own frame: the cut line lies along the local x axis and the remaining body occupies
 * local y &gt; 0. Besides spinning in the screen plane, the half also tips over in 3D around the cut line by a
 * {@code tilt} angle. Projecting a hemisphere tipped by {@code tilt} gives:
 * <ul>
 *   <li>the skin silhouette: the half-ellipse below the cut (mirrored once the half flips past 90 degrees),</li>
 *   <li>the cut face: an ellipse whose width is the cross-section along the cut and whose height is
 *       {@code depth * |sin(tilt)|}; it is visible when sin(tilt) &gt; 0,</li>
 *   <li>when the face points away, the rounded back of the half bulges past the cut line instead.</li>
 * </ul>
 * This cheap analytic projection makes the halves read convincingly as 3D pieces turning in the air.
 */
public final class FruitHalf extends Body {
    public final FruitKind kind;
    public final FruitSprites art;
    private final Image sprite;
    /** Radius of the cross-section along the cut line. */
    private final double faceR;
    /** Depth of the fruit toward the viewer (half-height of the face when seen head-on). */
    private final double depth;
    /** Distance from the cut line to the half's centre of mass. */
    private final double cy;
    private final double perp;
    private final double[] polyX, polyY;
    private final int polyN;
    public double tilt, tiltSpeed;
    public double age;
    public double dripTimer;

    private FruitHalf(FruitKind kind, FruitSprites art, Image sprite, double faceR, double perp,
                      double[] polyX, double[] polyY, int polyN) {
        this.kind = kind;
        this.art = art;
        this.sprite = sprite;
        this.faceR = faceR;
        this.depth = kind.depth();
        this.perp = perp;
        this.cy = 4 / (3 * Math.PI) * perp;
        this.polyX = polyX;
        this.polyY = polyY;
        this.polyN = polyN;
    }

    /**
     * Splits a fruit along a straight cut through its centre.
     *
     * @param cutAngle direction of the blade stroke in screen space (radians)
     * @param bladeVx  blade velocity, part of which is transferred to the pieces
     */
    public static FruitHalf[] split(Fruit f, double cutAngle, double bladeVx, double bladeVy) {
        FruitHalf[] halves = new FruitHalf[2];
        double bladeSpeed = Math.hypot(bladeVx, bladeVy);
        double push = bladeSpeed > 1 ? Math.min(260, bladeSpeed * 0.12) / bladeSpeed : 0;
        for (int side = 0; side < 2; side++) {
            double alpha = cutAngle + side * Math.PI;           // half frame rotation in the world
            double beta = alpha - f.rot;                        // half frame -> fruit frame
            Image sprite = f.art.halfSprite(beta);
            double faceR = MathUtil.ellipseRadius(f.kind.rx, f.kind.ry, beta);

            // Outline of the remaining half-ellipse in the half frame.
            double sb = Math.sin(beta), cb = Math.cos(beta);
            double A = -f.kind.rx * sb, B = f.kind.ry * cb;
            double psi = Math.atan2(A, B);
            double perp = Math.hypot(A, B);
            int n = 26;
            double[] px = new double[n], py = new double[n];
            for (int i = 0; i < n; i++) {
                double phi = -psi + Math.PI * i / (n - 1);
                double xf = f.kind.rx * Math.cos(phi), yf = f.kind.ry * Math.sin(phi);
                px[i] = cb * xf + sb * yf;
                py[i] = Math.max(0, -sb * xf + cb * yf);
            }
            FruitHalf h = new FruitHalf(f.kind, f.art, sprite, faceR, perp, px, py, n);
            // Place the centre of mass, then send the pieces apart perpendicular to the cut.
            double ox = -Math.sin(alpha), oy = Math.cos(alpha);
            h.x = f.x + ox * h.cy;
            h.y = f.y + oy * h.cy;
            h.rot = alpha;
            double sep = Rng.range(70, 150);
            h.vx = f.vx * 0.9 + ox * sep + bladeVx * push;
            h.vy = f.vy * 0.9 + oy * sep + bladeVy * push;
            h.spin = f.spin * 0.5 + (side == 0 ? -1 : 1) * Rng.range(1.2, 4.0);
            h.tilt = Rng.range(0.25, 0.6);
            h.tiltSpeed = Rng.range(1.3, 3.2);
            halves[side] = h;
        }
        return halves;
    }

    @Override
    public void step(double dt, double gravity) {
        super.step(dt, gravity);
        tilt += tiltSpeed * dt;
        age += dt;
    }

    /** Converts a point in the half's frame (origin on the cut line) to world coordinates. */
    public double worldX(double lx, double ly) {
        double flip = Math.cos(tilt) >= 0 ? 1 : -1;
        double yy = (ly - cy) * flip;
        return x + Math.cos(rot) * lx - Math.sin(rot) * yy;
    }

    public double worldY(double lx, double ly) {
        double flip = Math.cos(tilt) >= 0 ? 1 : -1;
        double yy = (ly - cy) * flip;
        return y + Math.sin(rot) * lx + Math.cos(rot) * yy;
    }

    public double faceRadius() {
        return faceR;
    }

    /** True while the juicy cut face is turned toward the viewer. */
    public boolean faceVisible() {
        return Math.sin(tilt) > 0.15;
    }

    public void drawShadow(GraphicsContext gc, View v) {
        double flip = Math.cos(tilt) >= 0 ? 1 : -1;
        v.local(gc, x + View.SHADOW_DX, y + View.SHADOW_DY, rot, 1, flip);
        gc.setFill(Shading.softShadow(0.34));
        double h = perp * 0.62 + depth * Math.abs(Math.sin(tilt)) * 0.4;
        gc.fillOval(-faceR * 1.05, -h + perp * 0.12, faceR * 2.1, h * 2);
    }

    public void draw(GraphicsContext gc, View v) {
        double s = Math.sin(tilt), c = Math.cos(tilt);
        double flip = c >= 0 ? 1 : -1;
        double as = Math.abs(s);
        v.local(gc, x, y, rot, 1, flip);
        gc.translate(0, -cy);
        double lx = View.lightLocalX(rot), ly = View.lightLocalY(rot) * flip;
        RadialGradient shade = Shading.shade(lx, ly, Math.max(faceR, perp), 1.0);
        double fh = depth * as;

        if (s < 0 && fh > 0.5) {
            // Seeing the rounded back: the dome bulges past the cut line.
            gc.setFill(art.meanSkin);
            gc.fillOval(-faceR, -fh, faceR * 2, fh * 2);
            gc.setFill(shade);
            gc.fillOval(-faceR, -fh, faceR * 2, fh * 2);
        }
        double size = art.skinSize;
        gc.drawImage(sprite, -size / 2, -size / 2, size, size);
        gc.setFill(shade);
        gc.fillPolygon(polyX, polyY, polyN);

        if (s > 0 && fh > 0.5) {
            gc.drawImage(art.face, -faceR, -fh, faceR * 2, fh * 2);
            // Faces seen at a grazing angle catch less light.
            double dark = (1 - s) * 0.42;
            if (dark > 0.01) {
                gc.setFill(Color.rgb(25, 6, 0, dark));
                gc.fillOval(-faceR, -fh, faceR * 2, fh * 2);
            }
            // Wet glint on the juicy surface.
            gc.setFill(Shading.glossy(0.42 * s * s));
            double gx = lx * 0.32 * faceR, gy = ly * 0.32 * fh;
            gc.fillOval(gx - faceR * 0.34, gy - fh * 0.2, faceR * 0.68, fh * 0.4);
        }
    }
}

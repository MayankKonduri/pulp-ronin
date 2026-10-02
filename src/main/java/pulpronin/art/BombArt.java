package pulpronin.art;

import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import pulpronin.gfx.Argb;
import pulpronin.gfx.Noise;
import pulpronin.gfx.Pixmap;

import static pulpronin.util.MathUtil.smoothstep;

/**
 * The bomb: a polished cast-iron sphere with a brass fuse collar and a braided fuse. A separate sprite holds
 * glowing magma cracks (Voronoi cell edges) that pulse on top of the shell to telegraph danger.
 */
public final class BombArt {
    public static final double R = 34;
    private static final int SCALE = FruitSprites.SCALE;

    public final Image body;
    public final Image cracks;
    /** Side of the square sprites in logical pixels. */
    public final double size;
    /** Position of the burning fuse tip in the bomb's local (unrotated) frame. */
    public final double fuseTipX = 10;
    public final double fuseTipY = -R - 21;

    /** Raw pixel data (computed off the FX thread). */
    public static final class Raw {
        final Pixmap body;
        final Pixmap cracks;

        Raw(Pixmap body, Pixmap cracks) {
            this.body = body;
            this.cracks = cracks;
        }
    }

    private BombArt(Image body, Image cracks, double size) {
        this.body = body;
        this.cracks = cracks;
        this.size = size;
    }

    public static Raw compute() {
        int n = (int) Math.ceil((R + 30) * 2 * SCALE);
        double c = n / 2.0;
        double aa = 1.0 / (SCALE * R);
        Pixmap body = Pixmap.render(n, n, (px, py) -> {
            double x = (px + 0.5 - c) / SCALE, y = (py + 0.5 - c) / SCALE;
            double d = Math.sqrt(x * x + y * y) / R;
            if (d > 1 + aa) return 0;
            double nz = Math.sqrt(Math.max(0, 1 - Math.min(1, d * d)));
            int col = Argb.mix(Argb.hex(0x16181c), Argb.hex(0x30343b), 0.5 + 0.5 * Noise.fbm(x * 0.06, y * 0.06, 4));
            double[] cell = new double[5];
            Noise.worley(x * 0.45, y * 0.45, 77, cell);
            if (cell[0] < 0.12) col = Argb.scale(col, 0.82);
            col = Argb.scale(col, 0.55 + 0.45 * Math.pow(nz, 0.5));
            double alpha = Math.max(0, Math.min(1, (1 - d) / aa + 0.5));
            return Argb.withAlpha(col, alpha);
        });
        Pixmap cracks = Pixmap.render(n, n, (px, py) -> {
            double x = (px + 0.5 - c) / SCALE, y = (py + 0.5 - c) / SCALE;
            double d = Math.sqrt(x * x + y * y) / R;
            if (d > 0.93) return 0;
            double u = x / R, v = y / R;
            double rho = Math.sqrt(Math.max(1e-4, 1 - v * v));
            double lon = Math.asin(Math.max(-1, Math.min(1, u / rho))), lat = Math.asin(Math.max(-1, Math.min(1, v)));
            double[] cell = new double[5];
            Noise.worley(lon * 2.6 + 3, lat * 2.6 - 1, 55, cell);
            double e = cell[1] - cell[0];
            double core = 1 - smoothstep(0.0, 0.05, e);
            double halo = 1 - smoothstep(0.0, 0.2, e);
            double fade = smoothstep(0.93, 0.6, d);
            double a = Math.max(core, halo * 0.35) * fade;
            if (a < 0.01) return 0;
            int col = Argb.mix(Argb.hex(0xff3a10), Argb.hex(0xffe08a), core);
            return Argb.withAlpha(col, Math.min(1, a));
        });
        return new Raw(body, cracks);
    }

    public static BombArt finish(Raw raw) {
        SnapshotParameters sp = new SnapshotParameters();
        sp.setFill(Color.TRANSPARENT);
        int n = raw.body.width;
        Canvas cv = new Canvas(n, n);
        GraphicsContext g = cv.getGraphicsContext2D();
        g.drawImage(raw.body.toImage(), 0, 0);
        g.setTransform(SCALE, 0, 0, SCALE, n / 2.0, n / 2.0);

        // Braided fuse.
        g.setLineCap(StrokeLineCap.ROUND);
        g.setStroke(Color.web("#4a3a22"));
        g.setLineWidth(4.4);
        g.beginPath();
        g.moveTo(0, -R - 4);
        g.bezierCurveTo(0, -R - 12, 9, -R - 12, 10, -R - 21);
        g.stroke();
        g.setStroke(Color.web("#c9b07a"));
        g.setLineWidth(3.0);
        g.stroke();
        g.setStroke(Color.web("#6b5530"));
        g.setLineWidth(3.0);
        g.setLineDashes(1.2, 1.6);
        g.stroke();
        g.setLineDashes((double[]) null);
        g.setFill(Color.web("#1c140c"));
        g.fillOval(8, -R - 23.5, 4.4, 4.4);

        // Brass collar.
        g.setFill(new LinearGradient(-9, 0, 9, 0, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#5c4316")), new Stop(0.35, Color.web("#f3d48a")),
                new Stop(0.6, Color.web("#b58b3a")), new Stop(1, Color.web("#4a340f"))));
        g.fillRoundRect(-9, -R - 7, 18, 11, 3, 3);
        g.setFill(Color.web("#2a1e08"));
        g.fillOval(-6.5, -R - 9, 13, 4.5);
        g.setStroke(Color.rgb(255, 240, 200, 0.45));
        g.setLineWidth(0.8);
        g.strokeLine(-8, -R - 1, 8, -R - 1);
        Image body = cv.snapshot(sp, null);
        return new BombArt(body, raw.cracks.toImage(), n / (double) SCALE);
    }
}

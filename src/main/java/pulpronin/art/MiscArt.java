package pulpronin.art;

import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import pulpronin.gfx.Argb;
import pulpronin.gfx.Noise;
import pulpronin.gfx.Pixmap;

import static pulpronin.util.MathUtil.clamp01;
import static pulpronin.util.MathUtil.smoothstep;

/**
 * Smaller procedural sprites: soft glow, smoke puff, cherry-blossom petals, the frost screen overlay,
 * the paper-lantern life icons and the window icon.
 */
public final class MiscArt {
    public final Image glow;
    public final Image smoke;
    public final Image frost;
    public final Image[] petals;
    public final Image lanternLit;
    public final Image lanternDark;
    /** Logical size of the lantern sprites (square). */
    public static final double LANTERN_SIZE = 76;

    /** Pixel data computed off the FX thread. */
    public static final class Raw {
        final Pixmap glow, smoke, frost;

        Raw(Pixmap glow, Pixmap smoke, Pixmap frost) {
            this.glow = glow;
            this.smoke = smoke;
            this.frost = frost;
        }
    }

    private MiscArt(Image glow, Image smoke, Image frost, Image[] petals, Image lanternLit, Image lanternDark) {
        this.glow = glow;
        this.smoke = smoke;
        this.frost = frost;
        this.petals = petals;
        this.lanternLit = lanternLit;
        this.lanternDark = lanternDark;
    }

    public static Raw compute() {
        Pixmap glow = Pixmap.render(64, 64, (px, py) -> {
            double x = (px + 0.5) / 32 - 1, y = (py + 0.5) / 32 - 1;
            double r = Math.sqrt(x * x + y * y);
            if (r >= 1) return 0;
            return Argb.withAlpha(0xFFFFFFFF, Math.pow(1 - r, 2.2));
        });
        Pixmap smoke = Pixmap.render(96, 96, (px, py) -> {
            double x = (px + 0.5) / 48 - 1, y = (py + 0.5) / 48 - 1;
            double r = Math.sqrt(x * x + y * y);
            double n = Noise.fbm(x * 2.5 + 4, y * 2.5, 4);
            double a = smoothstep(1.0, 0.15, r * (1 + 0.35 * n)) * 0.85;
            if (a <= 0.003) return 0;
            int c = Argb.mix(Argb.hex(0x2e2a27), Argb.hex(0x75706a), 0.5 + 0.6 * Noise.fbm(x * 3 + 9, y * 3, 3));
            return Argb.withAlpha(c, a);
        });
        int fw = 640, fh = 360;
        Pixmap frost = Pixmap.render(fw, fh, (px, py) -> {
            double ex = Math.min(px, fw - 1 - px) / (double) fw;
            double ey = Math.min(py, fh - 1 - py) / (double) fw;
            double d = Math.min(ex, ey);
            double n = Noise.fbm(px * 0.02, py * 0.02, 4);
            double f = smoothstep(0.17, 0.0, d + 0.05 * n);
            double cr = Noise.ridged(px * 0.03, py * 0.03, 5);
            double a = f * (0.25 + 0.75 * cr);
            if (a <= 0.004) return 0;
            int c = Argb.mix(Argb.hex(0xa9e6ff), Argb.hex(0xffffff), cr);
            return Argb.withAlpha(c, clamp01(a * 0.9));
        });
        return new Raw(glow, smoke, frost);
    }

    public static MiscArt finish(Raw raw) {
        Image[] petals = {petal(Color.web("#fff3f6"), Color.web("#f59fbe")), petal(Color.web("#ffe6ee"), Color.web("#ec86ab"))};
        return new MiscArt(raw.glow.toImage(), raw.smoke.toImage(), raw.frost.toImage(), petals,
                lantern(true), lantern(false));
    }

    private static SnapshotParameters transparent() {
        SnapshotParameters sp = new SnapshotParameters();
        sp.setFill(Color.TRANSPARENT);
        return sp;
    }

    /** A cherry-blossom petal with the characteristic notch at its tip, 32 x 24 logical pixels. */
    private static Image petal(Color base, Color tip) {
        int s = FruitSprites.SCALE;
        Canvas cv = new Canvas(32 * s, 24 * s);
        GraphicsContext g = cv.getGraphicsContext2D();
        g.setTransform(s, 0, 0, s, 16 * s, 12 * s);
        g.setFill(new LinearGradient(-8, 0, 8, 0, false, CycleMethod.NO_CYCLE, new Stop(0, base), new Stop(1, tip)));
        g.beginPath();
        g.moveTo(-8, 0);
        g.bezierCurveTo(-5, -7, 4, -7.5, 8, -2.5);
        g.lineTo(5.6, 0);
        g.lineTo(8, 2.5);
        g.bezierCurveTo(4, 7.5, -5, 7, -8, 0);
        g.closePath();
        g.fill();
        g.setStroke(Color.rgb(220, 110, 150, 0.35));
        g.setLineWidth(0.5);
        g.strokeLine(-7, 0, 5, 0);
        return cv.snapshot(transparent(), null);
    }

    /** Glowing red paper lantern (a life), or a dark, burnt-out one. */
    private static Image lantern(boolean lit) {
        int s = FruitSprites.SCALE;
        double size = LANTERN_SIZE;
        Canvas cv = new Canvas(size * s, size * s);
        GraphicsContext g = cv.getGraphicsContext2D();
        g.setTransform(s, 0, 0, s, size / 2 * s, size / 2 * s);
        if (lit) {
            g.setFill(new RadialGradient(0, 0, 0, 2, 36, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(255, 160, 60, 0.55)), new Stop(1, Color.rgb(255, 90, 20, 0))));
            g.fillOval(-36, -34, 72, 72);
        }
        // Hanging cord.
        g.setStroke(Color.web("#2a1a10"));
        g.setLineWidth(1.4);
        g.strokeLine(0, -30, 0, -21);
        // Paper body.
        Stop[] stops = lit
                ? new Stop[]{new Stop(0, Color.web("#ffe08a")), new Stop(0.45, Color.web("#f2552a")), new Stop(1, Color.web("#7e1208"))}
                : new Stop[]{new Stop(0, Color.web("#5b3a32")), new Stop(0.6, Color.web("#3a1f19")), new Stop(1, Color.web("#1c0e0b"))};
        g.setFill(new RadialGradient(0, 0, -3, 0, 20, false, CycleMethod.NO_CYCLE, stops));
        g.fillOval(-15, -19, 30, 38);
        // Bamboo ribs.
        g.setStroke(lit ? Color.rgb(110, 20, 0, 0.45) : Color.rgb(0, 0, 0, 0.45));
        g.setLineWidth(0.9);
        for (int i = -2; i <= 2; i++) {
            double w = Math.abs(i) * 6.2;
            g.strokeArc(-w, -19, w * 2 + 0.01, 38, i < 0 ? 90 : -90, 180, ArcType.OPEN);
        }
        for (int i = -2; i <= 2; i++) {
            double y = i * 6.5;
            double half = 15 * Math.sqrt(Math.max(0, 1 - Math.pow(y / 19, 2)));
            g.strokeLine(-half, y, half, y);
        }
        // Black caps.
        g.setFill(Color.web("#141010"));
        g.fillRoundRect(-9, -23, 18, 6, 3, 3);
        g.fillRoundRect(-8, 17, 16, 6, 3, 3);
        g.setFill(Color.rgb(255, 255, 255, 0.18));
        g.fillRoundRect(-8, -22.5, 16, 1.6, 1, 1);
        // Tassel.
        g.setLineCap(StrokeLineCap.ROUND);
        g.setStroke(lit ? Color.web("#f2b134") : Color.web("#5a4a30"));
        g.setLineWidth(1.2);
        for (int i = -2; i <= 2; i++) g.strokeLine(i * 0.9, 23, i * 1.4, 32);
        if (lit) {
            g.setFill(new RadialGradient(0, 0, -5, -6, 9, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(255, 255, 230, 0.55)), new Stop(1, Color.rgb(255, 255, 230, 0))));
            g.fillOval(-14, -15, 18, 18);
        }
        return cv.snapshot(transparent(), null);
    }

    /** Window icon: a watermelon slice cut by a glowing slash, at the requested pixel size. */
    public static Image appIcon(FruitSprites melon, int px) {
        Canvas cv = new Canvas(px, px);
        GraphicsContext g = cv.getGraphicsContext2D();
        double s = px / 64.0;
        g.setTransform(s, 0, 0, s, 0, 0);
        g.setFill(new RadialGradient(0, 0, 32, 26, 40, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#a0683a")), new Stop(1, Color.web("#3e2210"))));
        g.fillRoundRect(1, 1, 62, 62, 16, 16);
        for (int side = 0; side < 2; side++) {
            g.save();
            double off = side == 0 ? -2.5 : 2.5;
            g.translate(off, off);
            g.beginPath();
            // Half-plane on one side of the diagonal slash.
            if (side == 0) {
                g.moveTo(0, 0);
                g.lineTo(64, 0);
                g.lineTo(0, 64);
            } else {
                g.moveTo(64, 0);
                g.lineTo(64, 64);
                g.lineTo(0, 64);
            }
            g.closePath();
            g.clip();
            g.drawImage(melon.face, 9, 9, 46, 46);
            g.restore();
        }
        g.setStroke(Color.rgb(255, 255, 255, 0.85));
        g.setLineWidth(2.2);
        g.setLineCap(StrokeLineCap.ROUND);
        g.strokeLine(8, 56, 56, 8);
        return cv.snapshot(transparent(), null);
    }
}

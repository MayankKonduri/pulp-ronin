package pulpronin.art;

import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import pulpronin.gfx.Argb;
import pulpronin.gfx.Pixmap;

/**
 * All pre-rendered images for one kind of fruit: the whole fruit, its cut face, a soft juice-mist puff and
 * several tinted stain shapes. Sprites are rendered at 2x resolution so they stay sharp on HiDPI screens and
 * are smoothly supersampled on normal ones.
 *
 * <p>It can also produce the sprite of a sliced half on demand ({@link #halfSprite}): the whole-fruit sprite is
 * resampled into the half's own frame (cut line horizontal) and everything above the cut line is discarded.
 */
public final class FruitSprites {
    /** Sprite pixels per logical pixel. */
    public static final int SCALE = 2;
    public static final int FACE_PX = 256;
    private static final double FACE_R = 124;

    public final FruitKind kind;
    /** Whole fruit (texture + baked ambient occlusion + stems/leaves). */
    public final Image skin;
    /** Side of the square skin sprite in logical pixels; its centre is the fruit centre. */
    public final double skinSize;
    /** Cross-section texture on a unit disc; stretched to the real cut shape when drawn. */
    public final Image face;
    public final Image mist;
    public final Image[] stains;
    public final Color juice;
    public final Color juiceLight;
    /** Average skin colour, used to fill the back of a tumbling half. */
    public final Color meanSkin;

    private final int[] skinPre;
    private final int skinPx;

    /** Pixel data produced off the JavaFX thread; turned into images by {@link #finish}. */
    public static final class Raw {
        final FruitKind kind;
        final Pixmap body;
        final Pixmap face;
        final Pixmap mist;
        final Pixmap[] stains;
        final int meanSkin;

        Raw(FruitKind kind, Pixmap body, Pixmap face, Pixmap mist, Pixmap[] stains, int meanSkin) {
            this.kind = kind;
            this.body = body;
            this.face = face;
            this.mist = mist;
            this.stains = stains;
            this.meanSkin = meanSkin;
        }
    }

    private FruitSprites(FruitKind kind, Image skin, int[] skinPre, int skinPx, Image face, Image mist,
                         Image[] stains, int meanSkin) {
        this.kind = kind;
        this.skin = skin;
        this.skinPre = skinPre;
        this.skinPx = skinPx;
        this.skinSize = skinPx / (double) SCALE;
        this.face = face;
        this.mist = mist;
        this.stains = stains;
        this.juice = Argb.toColor(kind.juice);
        this.juiceLight = Argb.toColor(Argb.lighten(kind.juice, 0.35));
        this.meanSkin = Argb.toColor(meanSkin);
    }

    /** Pixel pass: evaluates the artist for every pixel of the body and the cut face (multi-threaded). */
    public static Raw compute(FruitKind k, SplatArt.Mask[] masks) {
        FruitArtist art = k.artist;
        double extent = k.maxRadius() * 1.2 + art.padding();
        int n = (int) Math.ceil(extent * 2 * SCALE);
        double c = n / 2.0;
        double aa = 1.0 / (SCALE * Math.min(k.rx, k.ry));
        Pixmap body = Pixmap.render(n, n, (px, py) -> {
            double x = (px + 0.5 - c) / SCALE, y = (py + 0.5 - c) / SCALE;
            double d = art.shape(k, x, y);
            if (d > 1 + aa) return 0;
            double dc = Math.min(d, 1);
            double nz = Math.sqrt(Math.max(0, 1 - dc * dc));
            int col = art.skin(k, x, y, x / k.rx, y / k.ry, nz);
            // Rotation-independent ambient occlusion: surfaces turning away from the viewer get darker.
            col = Argb.scale(col, 0.56 + 0.44 * Math.pow(nz, 0.5));
            double alpha = Math.max(0, Math.min(1, (1 - d) / aa + 0.5));
            return Argb.withAlpha(col, alpha);
        });

        double fc = FACE_PX / 2.0;
        double faa = 1.0 / FACE_R;
        Pixmap face = Pixmap.render(FACE_PX, FACE_PX, (px, py) -> {
            double x = (px + 0.5 - fc) / FACE_R, y = (py + 0.5 - fc) / FACE_R;
            double r = Math.sqrt(x * x + y * y);
            if (r > 1 + faa) return 0;
            int col = art.face(k, x, y, Math.min(r, 1), Math.atan2(y, x));
            double alpha = Math.max(0, Math.min(1, (1 - r) / faa + 0.5));
            return Argb.withAlpha(col, alpha);
        });

        int mistColor = Argb.lighten(k.juice, 0.18);
        Pixmap mist = Pixmap.render(48, 48, (px, py) -> {
            double x = (px + 0.5) / 24 - 1, y = (py + 0.5) / 24 - 1;
            double r2 = x * x + y * y;
            if (r2 >= 1) return 0;
            double a = (1 - r2) * (1 - r2) * 0.6;
            return Argb.withAlpha(mistColor, a);
        });

        Pixmap[] stains = new Pixmap[masks.length];
        for (int i = 0; i < masks.length; i++) {
            stains[i] = SplatArt.colorize(masks[i], k.juice, k == FruitKind.COCONUT ? 1.25 : 1.0);
        }

        // Alpha-weighted mean skin colour.
        double sr = 0, sg = 0, sb = 0, sw = 0;
        for (int p : body.pixels) {
            double a = Argb.a(p) / 255.0;
            if (a < 0.5) continue;
            sr += Argb.r(p) * a;
            sg += Argb.g(p) * a;
            sb += Argb.b(p) * a;
            sw += a;
        }
        int mean = sw > 0 ? Argb.rgb((int) (sr / sw), (int) (sg / sw), (int) (sb / sw)) : 0xFF808080;
        return new Raw(k, body, face, mist, stains, mean);
    }

    /** Vector pass + image upload. Must run on the JavaFX application thread (uses Canvas snapshots). */
    public static FruitSprites finish(Raw raw) {
        FruitKind k = raw.kind;
        SnapshotParameters sp = new SnapshotParameters();
        sp.setFill(Color.TRANSPARENT);

        int n = raw.body.width;
        Canvas cv = new Canvas(n, n);
        GraphicsContext g = cv.getGraphicsContext2D();
        g.drawImage(raw.body.toImage(), 0, 0);
        g.setTransform(SCALE, 0, 0, SCALE, n / 2.0, n / 2.0);
        k.artist.decorateSkin(g, k);
        WritableImage skin = cv.snapshot(sp, null);

        Canvas fcv = new Canvas(FACE_PX, FACE_PX);
        GraphicsContext fg = fcv.getGraphicsContext2D();
        fg.drawImage(raw.face.toImage(), 0, 0);
        fg.setTransform(1, 0, 0, 1, FACE_PX / 2.0, FACE_PX / 2.0);
        k.artist.decorateFace(fg, FACE_R, k);
        WritableImage face = fcv.snapshot(sp, null);

        Image[] stains = new Image[raw.stains.length];
        for (int i = 0; i < stains.length; i++) stains[i] = raw.stains[i].toImage();

        return new FruitSprites(k, skin, Pixmap.readPremultiplied(skin), n, face, raw.mist.toImage(), stains,
                raw.meanSkin);
    }

    /**
     * Builds the sprite of one sliced half. The half's frame has the cut line along its x axis and the
     * remaining body below it (y > 0). {@code beta} is the rotation that maps half-frame vectors into the
     * whole fruit's frame. Only the lower half of the rows needs resampling, which keeps slicing cheap.
     */
    public WritableImage halfSprite(double beta) {
        int n = skinPx;
        double c = n / 2.0;
        int[] out = new int[n * n];
        double cb = Math.cos(beta), sb = Math.sin(beta);
        int startRow = Math.max(0, (int) Math.floor(c - 1));
        for (int oy = startRow; oy < n; oy++) {
            double hy = oy + 0.5 - c;
            double cover = Math.max(0, Math.min(1, hy + 0.5));
            if (cover <= 0) continue;
            int row = oy * n;
            for (int ox = 0; ox < n; ox++) {
                double hx = ox + 0.5 - c;
                double sx = cb * hx - sb * hy + c - 0.5;
                double sy = sb * hx + cb * hy + c - 0.5;
                int p = sample(sx, sy, n);
                if (p == 0) continue;
                out[row + ox] = cover >= 1 ? p : scalePre(p, cover);
            }
        }
        return Pixmap.fromPremultiplied(out, n, n);
    }

    /** Bilinear sample of the premultiplied skin pixels. */
    private int sample(double sx, double sy, int n) {
        int x0 = (int) Math.floor(sx), y0 = (int) Math.floor(sy);
        if (x0 < -1 || y0 < -1 || x0 >= n || y0 >= n) return 0;
        double fx = sx - x0, fy = sy - y0;
        int p00 = px(x0, y0, n), p10 = px(x0 + 1, y0, n), p01 = px(x0, y0 + 1, n), p11 = px(x0 + 1, y0 + 1, n);
        if ((p00 | p10 | p01 | p11) == 0) return 0;
        double w00 = (1 - fx) * (1 - fy), w10 = fx * (1 - fy), w01 = (1 - fx) * fy, w11 = fx * fy;
        int a = (int) (((p00 >>> 24) * w00 + (p10 >>> 24) * w10 + (p01 >>> 24) * w01 + (p11 >>> 24) * w11) + 0.5);
        int r = (int) ((((p00 >> 16) & 255) * w00 + ((p10 >> 16) & 255) * w10 + ((p01 >> 16) & 255) * w01 + ((p11 >> 16) & 255) * w11) + 0.5);
        int g = (int) ((((p00 >> 8) & 255) * w00 + ((p10 >> 8) & 255) * w10 + ((p01 >> 8) & 255) * w01 + ((p11 >> 8) & 255) * w11) + 0.5);
        int b = (int) (((p00 & 255) * w00 + (p10 & 255) * w10 + (p01 & 255) * w01 + (p11 & 255) * w11) + 0.5);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private int px(int x, int y, int n) {
        if (x < 0 || y < 0 || x >= n || y >= n) return 0;
        return skinPre[y * n + x];
    }

    private static int scalePre(int p, double f) {
        int a = (int) ((p >>> 24) * f + 0.5), r = (int) (((p >> 16) & 255) * f + 0.5);
        int g = (int) (((p >> 8) & 255) * f + 0.5), b = (int) ((p & 255) * f + 0.5);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}

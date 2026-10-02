package pulpronin.art;

import pulpronin.entity.PowerUp;

import java.util.ArrayList;
import java.util.List;

import static pulpronin.gfx.Argb.hex;

/**
 * Catalogue of every fruit in the game: its size, juice colour, how glossy its skin is, and the
 * {@link FruitArtist} that procedurally paints its skin and cut face.
 *
 * <p>Sizes are in logical pixels (the game is laid out on a 1280 x 720 board). {@code rx}/{@code ry} are
 * the radii of the body ellipse in the fruit's own (unrotated) frame.
 */
public enum FruitKind {
    WATERMELON("Watermelon", 66, 52, 0xd9283a, 0.50, 0.36, 0.20, new WatermelonArtist(), null),
    ORANGE("Orange", 39, 38, 0xff9416, 0.42, 0.30, 0.16, CitrusArtist.orange(), null),
    LEMON("Lemon", 39, 30, 0xf5d92e, 0.42, 0.30, 0.16, CitrusArtist.lemon(), null),
    LIME("Lime", 31, 29, 0x9ccc32, 0.45, 0.30, 0.16, CitrusArtist.lime(), null),
    APPLE("Apple", 38, 36, 0xf2e2a6, 0.85, 0.26, 0.30, AppleArtist.red(), null),
    KIWI("Kiwi", 36, 29, 0x8fcf3a, 0.08, 0.50, 0.08, new KiwiArtist(), null),
    PEACH("Peach", 38, 37, 0xffb03f, 0.14, 0.55, 0.16, StoneFruitArtist.peach(), null),
    PLUM("Plum", 31, 33, 0x9a1952, 0.34, 0.34, 0.14, StoneFruitArtist.plum(), null),
    POMEGRANATE("Pomegranate", 41, 39, 0xb0102c, 0.38, 0.32, 0.16, new PomegranateArtist(), null),
    COCONUT("Coconut", 41, 40, 0xf3efe2, 0.06, 0.55, 0.05, new CoconutArtist(), null),

    FROST_PLUM("Frost Plum", 34, 36, 0x9fe4ff, 0.80, 0.30, 0.30, StoneFruitArtist.frost(), PowerUp.FROST),
    GOLDEN_APPLE("Golden Apple", 38, 36, 0xffcf3d, 0.95, 0.24, 0.40, AppleArtist.golden(), PowerUp.GOLD),
    DRAGON_FRUIT("Dragon Fruit", 37, 42, 0xf3b8d6, 0.55, 0.30, 0.18, new DragonFruitArtist(), PowerUp.FRENZY);

    public final String label;
    public final double rx;
    public final double ry;
    /** Juice colour (0xRRGGBB) used for droplets, mist and stains. */
    public final int juice;
    /** Strength of the sharp specular hotspot (0 = matte, 1 = mirror-like). */
    public final double specAlpha;
    /** Size of the specular hotspot relative to the radius. */
    public final double specSize;
    /** Strength of the broad soft sheen around the hotspot. */
    public final double sheenAlpha;
    public final FruitArtist artist;
    /** Non-null for the special glowing power-up fruits. */
    public final PowerUp powerUp;

    FruitKind(String label, double rx, double ry, int juice, double specAlpha, double specSize,
              double sheenAlpha, FruitArtist artist, PowerUp powerUp) {
        this.label = label;
        this.rx = rx;
        this.ry = ry;
        this.juice = hex(juice);
        this.specAlpha = specAlpha;
        this.specSize = specSize;
        this.sheenAlpha = sheenAlpha;
        this.artist = artist;
        this.powerUp = powerUp;
    }

    /** Depth of the fruit (toward the viewer); used for the size of the cut face. */
    public double depth() {
        return Math.min(rx, ry);
    }

    /** Radius used for blade collision tests (slightly generous so slices feel fair). */
    public double hitRadius() {
        return (rx + ry) * 0.5 + 4;
    }

    public double maxRadius() {
        return Math.max(rx, ry);
    }

    /** All the ordinary fruits that make up normal waves. */
    public static List<FruitKind> regular() {
        List<FruitKind> list = new ArrayList<>();
        for (FruitKind k : values()) {
            if (k.powerUp == null) list.add(k);
        }
        return list;
    }

    public static FruitKind forPowerUp(PowerUp p) {
        for (FruitKind k : values()) {
            if (k.powerUp == p) return k;
        }
        throw new IllegalArgumentException(String.valueOf(p));
    }
}

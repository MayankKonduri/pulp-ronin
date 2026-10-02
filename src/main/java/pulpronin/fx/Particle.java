package pulpronin.fx;

import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import pulpronin.art.FruitSprites;

/**
 * One particle. A single mutable class covers every particle type (juice droplets, mist, sparks, smoke,
 * petals...) so instances can be pooled and recycled instead of allocated every frame.
 */
public final class Particle {
    public static final int DROPLET = 0;
    public static final int MIST = 1;
    public static final int SPARK = 2;
    public static final int SMOKE = 3;
    public static final int PETAL = 4;
    public static final int SLASH = 5;
    public static final int SHARD = 6;
    public static final int STAR = 7;
    public static final int RING = 8;

    public int type;
    public double x, y, vx, vy;
    public double life, maxLife;
    public double size;
    public double rot, spin;
    /** Fraction of velocity lost per second. */
    public double drag;
    /** Multiplier on world gravity (0 = floats). */
    public double gravity;
    public double phase;
    public Color color;
    public Image image;
    /** Fruit the juice came from (droplets leave matching stains when they land). */
    public FruitSprites source;

    void reset() {
        x = y = vx = vy = 0;
        life = maxLife = 1;
        size = 1;
        rot = spin = 0;
        drag = 0;
        gravity = 0;
        phase = 0;
        color = Color.WHITE;
        image = null;
        source = null;
    }

    /** 1 at birth, 0 at death. */
    public double remaining() {
        return Math.max(0, life / maxLife);
    }
}

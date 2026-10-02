package pulpronin.entity;

import javafx.scene.paint.Color;

/**
 * Special effects granted by slicing one of the rare glowing power-up fruits.
 */
public enum PowerUp {
    /** Frost Plum: time flows at half speed for a few seconds. */
    FROST("FROST!", "Time slows", Color.web("#8fe3ff"), 6.0),
    /** Golden Apple: every point is doubled. */
    GOLD("DOUBLE POINTS!", "Every slice is worth 2x", Color.web("#ffd34d"), 8.0),
    /** Dragon Fruit: a flurry of fruit pours in from both sides. */
    FRENZY("FRENZY!", "Fruit flurry", Color.web("#ff6fb0"), 5.5);

    public final String banner;
    public final String description;
    public final Color color;
    /** Duration in seconds of real time. */
    public final double duration;

    PowerUp(String banner, String description, Color color, double duration) {
        this.banner = banner;
        this.description = description;
        this.color = color;
        this.duration = duration;
    }
}

package pulpronin.core;

/**
 * The two ways to play.
 */
public enum GameMode {
    /** Three lives, bombs end the run, difficulty keeps rising. */
    CLASSIC("CLASSIC", "classic"),
    /** Ninety relaxing seconds: no bombs, no lives, just fruit. */
    ZEN("ZEN", "zen");

    public final String title;
    /** Key used when saving the high score. */
    public final String key;

    GameMode(String title, String key) {
        this.title = title;
        this.key = key;
    }

    public static final double ZEN_SECONDS = 90;
}

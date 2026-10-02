package pulpronin.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Persists the best score for each mode (and the mute setting) in a small properties file in the user's
 * home directory: {@code ~/.pulp-ronin/scores.properties}. Failures to read or write are ignored so a
 * read-only home directory never crashes the game.
 */
public final class HighScores {
    private final Path file;
    private final Properties props = new Properties();

    public HighScores() {
        this(Paths.get(System.getProperty("user.home"), ".pulp-ronin", "scores.properties"));
    }

    public HighScores(Path file) {
        this.file = file;
        load();
    }

    private void load() {
        if (!Files.exists(file)) return;
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        } catch (IOException | IllegalArgumentException e) {
            props.clear();
        }
    }

    private void save() {
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                props.store(out, "Pulp Ronin high scores");
            }
        } catch (IOException e) {
            System.err.println("Could not save high scores: " + e.getMessage());
        }
    }

    public int best(GameMode mode) {
        try {
            return Integer.parseInt(props.getProperty(mode.key + ".best", "0").trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Records a finished game. Returns true if it set a new record. */
    public boolean submit(GameMode mode, int score) {
        if (score > best(mode)) {
            props.setProperty(mode.key + ".best", Integer.toString(score));
            save();
            return true;
        }
        return false;
    }

    public boolean muted() {
        return Boolean.parseBoolean(props.getProperty("audio.muted", "false"));
    }

    public void setMuted(boolean muted) {
        props.setProperty("audio.muted", Boolean.toString(muted));
        save();
    }

    public Path location() {
        return file;
    }
}

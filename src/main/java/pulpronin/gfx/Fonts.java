package pulpronin.gfx;

import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Picks the best available system fonts (no font files ship with the game) and caches Font objects.
 * The "display" face is a heavy condensed font for titles and scores; "body" is used for hints and stats.
 */
public final class Fonts {
    private static final List<String> DISPLAY_CANDIDATES = List.of(
            "Impact", "Haettenschweiler", "Anton", "Bebas Neue", "Arial Black", "Segoe UI Black",
            "Franklin Gothic Heavy", "Helvetica Neue", "DejaVu Sans");
    private static final List<String> BODY_CANDIDATES = List.of(
            "Segoe UI Semibold", "Segoe UI", "Helvetica Neue", "Avenir Next", "Arial", "Ubuntu", "DejaVu Sans");

    private static String displayFamily;
    private static boolean displayNeedsWeight;
    private static String bodyFamily;
    private static final Map<Long, Font> CACHE = new HashMap<>();
    private static final Map<String, Double> WIDTHS = new HashMap<>();

    private Fonts() {
    }

    private static void init() {
        if (displayFamily != null) return;
        Set<String> available = new HashSet<>(Font.getFamilies());
        displayFamily = pick(available, DISPLAY_CANDIDATES);
        // Impact-style fonts are already heavy; generic fallbacks need an explicit black weight.
        displayNeedsWeight = !(displayFamily.equals("Impact") || displayFamily.equals("Haettenschweiler")
                || displayFamily.equals("Anton") || displayFamily.equals("Bebas Neue"));
        bodyFamily = pick(available, BODY_CANDIDATES);
    }

    private static String pick(Set<String> available, List<String> candidates) {
        for (String c : candidates) {
            if (available.contains(c)) return c;
        }
        return Font.getDefault().getFamily();
    }

    /** Heavy font for titles, scores and banners. */
    public static Font display(double size) {
        init();
        long key = 1_000_000L + Math.round(size * 10);
        return CACHE.computeIfAbsent(key, k -> displayNeedsWeight
                ? Font.font(displayFamily, FontWeight.BLACK, size)
                : Font.font(displayFamily, size));
    }

    /** Clean UI font for smaller text. */
    public static Font body(double size, boolean bold) {
        init();
        long key = (bold ? 3_000_000L : 2_000_000L) + Math.round(size * 10);
        return CACHE.computeIfAbsent(key, k -> Font.font(bodyFamily, bold ? FontWeight.BOLD : FontWeight.NORMAL, size));
    }

    /** Measures the advance width of a string in a font (cached, as Text layout is relatively slow). */
    public static double width(Font font, String s) {
        String key = font.getName() + '|' + font.getSize() + '|' + s;
        Double w = WIDTHS.get(key);
        if (w == null) {
            Text t = new Text(s);
            t.setFont(font);
            w = t.getLayoutBounds().getWidth();
            if (WIDTHS.size() > 4000) WIDTHS.clear();
            WIDTHS.put(key, w);
        }
        return w;
    }
}

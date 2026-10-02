package pulpronin;

/**
 * Plain main class used by the runnable "fat" jar.
 *
 * <p>When JavaFX is on the class path (as in a single jar) the JVM refuses to start a main class that itself
 * extends {@code javafx.application.Application}. Launching through this small trampoline avoids that check.
 */
public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        PulpRoninApp.main(args);
    }
}

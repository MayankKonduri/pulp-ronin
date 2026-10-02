package pulpronin;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.stage.Screen;
import javafx.stage.Stage;
import pulpronin.core.Assets;
import pulpronin.core.FramePacer;
import pulpronin.core.Game;
import pulpronin.core.GameMode;
import pulpronin.core.HighScores;
import pulpronin.dev.Benchmark;
import pulpronin.dev.CaptureMode;
import pulpronin.dev.IconExport;
import pulpronin.gfx.Fonts;
import pulpronin.gfx.PngWriter;
import pulpronin.gfx.TextFx;
import pulpronin.gfx.View;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * JavaFX entry point. Builds the window (a single full-window {@link Canvas}), shows a loading screen while
 * the procedural art and sounds are generated, then runs the game loop with an {@link AnimationTimer}, which
 * fires once per screen refresh (60 times a second on typical displays).
 */
public final class PulpRoninApp extends Application {
    private Canvas canvas;
    private Stage stage;
    private Game game;
    private Runnable audioShutdown = () -> { };
    private final Assets.Loader loader = new Assets.Loader();
    private double loadingTime;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        canvas = new Canvas(View.W, View.H);
        Pane root = new Pane(canvas);
        root.setStyle("-fx-background-color: #0a0603;");
        canvas.widthProperty().bind(root.widthProperty());
        canvas.heightProperty().bind(root.heightProperty());
        // Open at 1280x720, shrunk (keeping the aspect ratio) if the screen is smaller than that.
        javafx.geometry.Rectangle2D usable = Screen.getPrimary().getVisualBounds();
        double fit = Math.min(1, Math.min((usable.getWidth() - 40) / View.W, (usable.getHeight() - 60) / View.H));
        Scene scene = new Scene(root, Math.round(View.W * fit), Math.round(View.H * fit), Color.BLACK);
        stage.setScene(scene);
        stage.setTitle("Pulp Ronin");
        stage.setMinWidth(640);
        stage.setMinHeight(400);
        stage.setFullScreenExitHint("");
        stage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        stage.show();

        List<String> args = getParameters().getRaw();
        Path capture = null, icons = null;
        for (int i = 0; i < args.size() - 1; i++) {
            if (args.get(i).equals("--capture")) capture = Paths.get(args.get(i + 1));
            if (args.get(i).equals("--export-icons")) icons = Paths.get(args.get(i + 1));
        }
        final Path captureDir = capture;
        final Path iconDir = icons;
        final boolean benchmark = args.contains("--benchmark");

        // Sharper board on large / HiDPI screens, capped for memory.
        Screen screen = Screen.getPrimary();
        double screenScale = Math.max(screen.getBounds().getWidth() * screen.getOutputScaleX() / View.W,
                screen.getBounds().getHeight() * screen.getOutputScaleY() / View.H);
        double boardScale = Math.max(1, Math.min(2, screenScale));

        AnimationTimer loading = new AnimationTimer() {
            private long last;

            @Override
            public void handle(long now) {
                double dt = last == 0 ? 0 : (now - last) / 1e9;
                last = now;
                loadingTime += dt;
                renderLoading(canvas.getGraphicsContext2D());
            }
        };
        loading.start();

        loader.start(boardScale, assets -> {
            loading.stop();
            if (iconDir != null) {
                try {
                    IconExport.export(assets, iconDir);
                    System.out.println("Icons written to " + iconDir.toAbsolutePath());
                } catch (Exception e) {
                    e.printStackTrace();
                }
                Platform.exit();
                return;
            }
            stage.getIcons().setAll(assets.icons);
            assets.audio.start();
            audioShutdown = assets.audio::shutdown;
            boolean devMode = captureDir != null || benchmark;
            // Developer runs keep their scores in a throwaway file so they never touch the player's records.
            HighScores scores = devMode
                    ? new HighScores(Paths.get(System.getProperty("java.io.tmpdir"), "pulp-ronin-dev-scores.properties"))
                    : new HighScores();
            game = new Game(assets, scores);
            game.setQuitHandler(Platform::exit);
            installInput(scene);
            if (captureDir != null) {
                new CaptureMode(game, canvas, captureDir).start();
            } else if (benchmark) {
                new Benchmark(game, canvas).start();
            } else {
                startLoop();
            }
        }, error -> {
            loading.stop();
            error.printStackTrace();
            Platform.exit();
        });
    }

    private void startLoop() {
        new AnimationTimer() {
            private final FramePacer pacer = new FramePacer();
            private long last;

            @Override
            public void handle(long now) {
                double raw = last == 0 ? 1 / 60.0 : (now - last) / 1e9;
                last = now;
                // Smooth out timer jitter and clamp long stalls so the physics never jumps.
                game.update(pacer.next(raw));
                // Skip drawing while minimised: the canvas would otherwise queue commands it never flushes.
                if (!stage.isIconified()) {
                    game.render(canvas.getGraphicsContext2D(), canvas.getWidth(), canvas.getHeight());
                }
            }
        }.start();
    }

    private void installInput(Scene scene) {
        scene.setCursor(Cursor.NONE);
        scene.setOnMousePressed(e -> game.mousePressed(e.getX(), e.getY()));
        scene.setOnMouseDragged(e -> game.mouseDragged(e.getX(), e.getY()));
        scene.setOnMouseReleased(e -> game.mouseReleased());
        scene.setOnMouseMoved(e -> game.mouseMoved(e.getX(), e.getY()));
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
        stage.focusedProperty().addListener((obs, was, focused) -> {
            if (!focused) game.setPaused(true);
        });
    }

    private void onKey(KeyEvent e) {
        KeyCode k = e.getCode();
        switch (k) {
            case ESCAPE: game.escape(); break;
            case P: game.togglePause(); break;
            case SPACE:
                if (game.isPaused()) game.setPaused(false);
                else if (game.screen() == Game.Screen.PLAYING) game.togglePause();
                else game.confirm();
                break;
            case ENTER: game.confirm(); break;
            case Q: game.quitToMenu(); break;
            case M: game.toggleMute(); break;
            case F11: stage.setFullScreen(!stage.isFullScreen()); break;
            case F:
                // Ctrl+Cmd+F is the standard macOS full-screen shortcut (F11 is taken by the system there).
                if (e.isMetaDown() && e.isControlDown()) stage.setFullScreen(!stage.isFullScreen());
                else return;
                break;
            case F3: game.toggleFps(); break;
            case F2: screenshot(); break;
            case DIGIT1: case NUMPAD1: game.pickMode(GameMode.CLASSIC); break;
            case DIGIT2: case NUMPAD2: game.pickMode(GameMode.ZEN); break;
            default: return;
        }
        e.consume();
    }

    /** Saves the current frame to ~/Pictures/Pulp Ronin (or the home folder if there is no Pictures folder). */
    private void screenshot() {
        try {
            WritableImage img = canvas.snapshot(null, null);
            Path pictures = Paths.get(System.getProperty("user.home"), "Pictures");
            Path dir = (pictures.toFile().isDirectory() ? pictures : Paths.get(System.getProperty("user.home"))).resolve("Pulp Ronin");
            String name = "pulp-ronin-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".png";
            PngWriter.write(img, dir.resolve(name));
            game.world().popups.banner("SCREENSHOT SAVED", dir.resolve(name).toString(), Color.web("#cfe8ff"), 1.6);
        } catch (Exception ex) {
            System.err.println("Screenshot failed: " + ex.getMessage());
        }
    }

    private void renderLoading(GraphicsContext gc) {
        double w = canvas.getWidth(), h = canvas.getHeight();
        View v = new View();
        v.fit(w, h);
        gc.setTransform(1, 0, 0, 1, 0, 0);
        gc.setFill(Color.rgb(12, 7, 4));
        gc.fillRect(0, 0, w, h);
        v.base(gc);
        double pulse = 0.85 + 0.15 * Math.sin(loadingTime * 3);
        TextFx.draw(gc, "PULP RONIN", View.W / 2, View.H / 2 - 40, Fonts.display(84),
                new LinearGradient(0, -40, 0, 40, false, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web("#fff6c8")), new Stop(0.6, Color.web("#ff9a2a")), new Stop(1, Color.web("#b81e10"))),
                Color.web("#2a0c03"), 10, 3);
        double p = loader.progress();
        double bw = 420, bx = View.W / 2 - bw / 2, by = View.H / 2 + 30;
        gc.setFill(Color.rgb(255, 255, 255, 0.08));
        gc.fillRoundRect(bx, by, bw, 10, 10, 10);
        gc.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#ff5a2a")), new Stop(1, Color.web("#ffd36b"))));
        gc.fillRoundRect(bx, by, Math.max(10, bw * p), 10, 10, 10);
        gc.setGlobalAlpha(pulse);
        TextFx.draw(gc, loader.stage() + "…", View.W / 2, by + 40, Fonts.body(18, true), Color.web("#f3dcc0"), null, 0, 0);
        gc.setGlobalAlpha(1);
    }

    @Override
    public void stop() {
        audioShutdown.run();
    }
}

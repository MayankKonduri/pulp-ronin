package pulpronin.core;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import pulpronin.entity.Bomb;
import pulpronin.entity.Fruit;
import pulpronin.entity.PowerUp;
import pulpronin.gfx.Fonts;
import pulpronin.gfx.TextFx;
import pulpronin.gfx.View;
import pulpronin.ui.GameOverScreen;
import pulpronin.ui.Hud;
import pulpronin.ui.MenuScreen;
import pulpronin.util.MathUtil;

/**
 * The game's state machine and rules.
 *
 * <p>Screens: MENU -> PLAYING -> GAME_OVER (and back). While playing, a round goes through INTRO ("Ready?
 * Slice!"), ACTIVE and ENDING (the explosion or final miss plays out before the results appear).
 *
 * <p>Rules handled here: +1 per fruit (x2 while Golden), combos of 3+ fruit in one stroke award a bonus and
 * 4+ trigger slow motion, power-ups, three lives in Classic (a dropped fruit burns out a lantern), bombs end
 * Classic immediately, and Zen ends after 90 seconds.
 */
public final class Game implements World.Listener, MenuScreen.Actions, GameOverScreen.Actions {
    public enum Screen { MENU, PLAYING, GAME_OVER }

    private enum Phase { INTRO, ACTIVE, ENDING }

    private static final double COMBO_WINDOW = 0.3;
    private static final Color BLADE_DEFAULT = Color.web("#9fd6ff");

    private final Assets assets;
    private final World world;
    private final HighScores scores;
    private final ScoreKeeper score = new ScoreKeeper();
    private final Hud hud;
    private final MenuScreen menu;
    private final GameOverScreen over;
    private final View view = new View();
    private Runnable quitHandler = () -> { };

    private Screen screen = Screen.MENU;
    private Phase phase = Phase.INTRO;
    private double phaseTime;
    private int introStage;
    private GameMode mode = GameMode.CLASSIC;
    private Spawner spawner;
    private boolean paused;
    private boolean showFps;
    private double fps = 60;

    private int comboCount, comboStroke;
    private double comboTimer, comboX, comboY;
    private final double[] powerTimers = new double[PowerUp.values().length];
    private String endTitle = "GAME OVER", endReason = "";
    private double endTimer;

    private double fade = 1, fadeTarget = 0;
    private Runnable fadeAction;

    public Game(Assets assets, HighScores scores) {
        this.assets = assets;
        this.scores = scores;
        this.world = new World(assets);
        this.world.listener = this;
        this.hud = new Hud(assets);
        this.menu = new MenuScreen(world, scores, this);
        this.over = new GameOverScreen(world, this);
        assets.audio.setMuted(scores.muted());
        menu.enter();
    }

    public World world() {
        return world;
    }

    public View view() {
        return view;
    }

    public Screen screen() {
        return screen;
    }

    public void setQuitHandler(Runnable r) {
        quitHandler = r;
    }

    // ------------------------------------------------------------------------------------------------
    // Screen flow
    // ------------------------------------------------------------------------------------------------

    /** Fades to black, runs the action, then fades back in. */
    private void transition(Runnable action) {
        fadeTarget = 1;
        fadeAction = action;
    }

    @Override
    public void play(GameMode m) {
        transition(() -> startRound(m));
    }

    @Override
    public void quit() {
        quitHandler.run();
    }

    @Override
    public void retry() {
        transition(() -> startRound(mode));
    }

    @Override
    public void menu() {
        transition(this::enterMenu);
    }

    private void enterMenu() {
        world.clearAll();
        world.gravity = World.BASE_GRAVITY;
        screen = Screen.MENU;
        paused = false;
        menu.enter();
    }

    private void startRound(GameMode m) {
        mode = m;
        world.clearAll();
        world.petalRate = 0.2;
        score.reset();
        hud.reset();
        spawner = new Spawner(world, mode);
        spawner.stageListener = stage -> {
            world.popups.banner("STAGE " + stage, "The fruit flies faster", Color.web("#ffb347"), 1.6);
            assets.audio.taiko(0.7);
        };
        comboCount = 0;
        comboTimer = 0;
        java.util.Arrays.fill(powerTimers, 0);
        screen = Screen.PLAYING;
        phase = Phase.INTRO;
        phaseTime = 0;
        introStage = 0;
        paused = false;
    }

    private void endRound(String title, String reason, double delay) {
        if (phase == Phase.ENDING) return;
        finishCombo();
        phase = Phase.ENDING;
        endTitle = title;
        endReason = reason;
        endTimer = delay;
    }

    private void showResults() {
        boolean record = scores.submit(mode, score.score);
        int best = scores.best(mode);
        over.show(mode, score, best, record, endTitle, endReason);
        screen = Screen.GAME_OVER;
        assets.audio.gameOver();
        java.util.Arrays.fill(powerTimers, 0);
    }

    // ------------------------------------------------------------------------------------------------
    // World events
    // ------------------------------------------------------------------------------------------------

    @Override
    public void fruitSliced(Fruit f, double angle) {
        if (screen != Screen.PLAYING || phase != Phase.ACTIVE) return;
        int stroke = world.blade.strokeId();
        if (comboCount > 0 && stroke == comboStroke && comboTimer > 0) {
            comboCount++;
        } else {
            finishCombo();
            comboCount = 1;
            comboStroke = stroke;
        }
        comboTimer = COMBO_WINDOW;
        comboX = f.x;
        comboY = f.y;
        int mult = powerTimers[PowerUp.GOLD.ordinal()] > 0 ? 2 : 1;
        score.add(mult);
        score.sliced++;
        world.popups.score(f.x, f.y - f.kind.maxRadius(), "+" + mult, mult > 1 ? Color.web("#ffd34d") : Color.WHITE);
        if (comboCount == 4) {
            world.time.comboSlowMo(0.3, 1.1);
            world.camera.addTrauma(0.15);
        }
        if (f.kind.powerUp != null) activate(f.kind.powerUp, f);
    }

    @Override
    public void bombSliced(Bomb b) {
        if (screen != Screen.PLAYING || phase != Phase.ACTIVE) return;
        world.detonate(b);
        endRound("GAME OVER", "You sliced a bomb!", 2.3);
    }

    @Override
    public void fruitMissed(Fruit f) {
        if (screen != Screen.PLAYING || phase != Phase.ACTIVE || mode != GameMode.CLASSIC) return;
        if (f.kind.powerUp != null) return;
        score.lives = Math.max(0, score.lives - 1);
        score.missed++;
        world.popups.miss(f.x);
        assets.audio.lifeLost();
        world.camera.addTrauma(0.3);
        world.camera.flash(0.22, Color.web("#ff2a1a"), 1.2);
        if (score.lives == 0) {
            world.time.drama(0.25, 1.3);
            endRound("GAME OVER", "Three fruits hit the floor", 1.7);
        }
    }

    private void finishCombo() {
        if (comboCount >= 3) {
            int mult = powerTimers[PowerUp.GOLD.ordinal()] > 0 ? 2 : 1;
            int bonus = comboCount * mult;
            score.add(bonus);
            score.bestCombo = Math.max(score.bestCombo, comboCount);
            world.popups.combo(comboX, comboY - 40, comboCount, bonus);
            assets.audio.combo(comboCount);
            world.camera.addTrauma(0.12 + comboCount * 0.02);
        } else if (comboCount > 0) {
            score.bestCombo = Math.max(score.bestCombo, comboCount);
        }
        comboCount = 0;
    }

    private void activate(PowerUp p, Fruit f) {
        powerTimers[p.ordinal()] = p.duration;
        score.powerUps++;
        world.popups.banner(p.banner, p.description, p.color, 1.6);
        world.camera.flash(0.35, p.color, 1.4);
        assets.audio.powerUp(p);
        switch (p) {
            case FROST:
                world.time.frost(p.duration);
                break;
            case FRENZY:
                spawner.startFrenzy(p.duration);
                break;
            default:
                break;
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Update
    // ------------------------------------------------------------------------------------------------

    public void update(double realDt) {
        if (fadeTarget > fade) {
            fade = Math.min(1, fade + realDt / 0.3);
            if (fade >= 1 && fadeAction != null) {
                Runnable r = fadeAction;
                fadeAction = null;
                r.run();
                fadeTarget = 0;
            }
        } else if (fade > fadeTarget) {
            fade = Math.max(0, fade - realDt / 0.4);
        }
        if (realDt > 0) fps = fps * 0.95 + (1 / realDt) * 0.05;
        if (paused) {
            world.blade.clearSegments();
            return;
        }
        assets.audio.update(realDt);

        switch (screen) {
            case MENU:
                menu.update(realDt);
                menu.testBlade();
                world.processBlade(true);
                world.update(realDt);
                break;
            case PLAYING:
                updatePlaying(realDt);
                break;
            case GAME_OVER:
                over.update(realDt);
                over.testBlade();
                world.processBlade(true);
                world.update(realDt);
                break;
            default:
                break;
        }
        score.update(realDt);
        hud.update(realDt, score);
    }

    private void updatePlaying(double realDt) {
        phaseTime += realDt;
        if (phase == Phase.INTRO) {
            if (introStage == 0) {
                introStage = 1;
                world.popups.banner("READY?", null, Color.web("#ffd27a"), 0.9);
                assets.audio.taiko(0.5);
            }
            if (introStage == 1 && phaseTime >= 1.0) {
                introStage = 2;
                world.popups.banner("SLICE!", null, Color.web("#ff8a3d"), 0.8);
                assets.audio.taiko(0.9);
                world.camera.addTrauma(0.15);
            }
            if (phaseTime >= 1.35) {
                phase = Phase.ACTIVE;
                phaseTime = 0;
            }
        }

        boolean bladeLive = phase == Phase.ACTIVE;
        if (bladeLive && world.blade.speed() > 1400 && world.blade.isDown()) {
            assets.audio.swoosh(world.blade.cursorX(), world.blade.speed());
        }
        world.processBlade(bladeLive);
        world.update(realDt);
        double dt = world.lastGameDt();

        if (phase == Phase.ACTIVE) {
            score.elapsed += dt;
            for (int i = 0; i < powerTimers.length; i++) powerTimers[i] = Math.max(0, powerTimers[i] - realDt);
            spawner.allowPowerUps = noPowerActive();
            spawner.update(dt);
            if (comboCount > 0) {
                comboTimer -= dt;
                if (comboTimer <= 0 || !world.blade.isDown() || world.blade.strokeId() != comboStroke) finishCombo();
            }
            if (mode == GameMode.ZEN && score.elapsed >= GameMode.ZEN_SECONDS) {
                world.popups.banner("TIME'S UP!", null, Color.web("#9fe0c8"), 1.5);
                assets.audio.taiko(1.0);
                endRound("TIME'S UP", "A peaceful ninety seconds", 2.0);
            }
        } else if (phase == Phase.ENDING) {
            endTimer -= realDt;
            if (endTimer <= 0) showResults();
        }
    }

    private boolean noPowerActive() {
        for (double t : powerTimers) if (t > 0) return false;
        return true;
    }

    // ------------------------------------------------------------------------------------------------
    // Input
    // ------------------------------------------------------------------------------------------------

    public void mousePressed(double canvasX, double canvasY) {
        if (paused) {
            setPaused(false);
            return;
        }
        world.blade.press(view.toLogicalX(canvasX), view.toLogicalY(canvasY), World.nowSeconds());
    }

    public void mouseDragged(double canvasX, double canvasY) {
        world.blade.drag(view.toLogicalX(canvasX), view.toLogicalY(canvasY), World.nowSeconds());
    }

    public void mouseMoved(double canvasX, double canvasY) {
        world.blade.move(view.toLogicalX(canvasX), view.toLogicalY(canvasY));
    }

    public void mouseReleased() {
        world.blade.release();
    }

    public void togglePause() {
        if (screen == Screen.PLAYING && phase != Phase.ENDING) setPaused(!paused);
    }

    public void setPaused(boolean p) {
        if (screen != Screen.PLAYING) {
            paused = false;
            return;
        }
        paused = p;
        if (p) {
            world.blade.release();
            assets.audio.fuse(false, 0);
        }
    }

    public boolean isPaused() {
        return paused;
    }

    /** Escape: pause/resume while playing, go to the menu from results, quit from the menu. */
    public void escape() {
        switch (screen) {
            case PLAYING:
                togglePause();
                break;
            case GAME_OVER:
                over.keyMenu();
                break;
            default:
                quitHandler.run();
                break;
        }
    }

    public void confirm() {
        if (screen == Screen.GAME_OVER) over.keyRetry();
        else if (screen == Screen.MENU) menu.pick(GameMode.CLASSIC);
        else if (paused) setPaused(false);
    }

    public void pickMode(GameMode m) {
        if (screen == Screen.MENU) menu.pick(m);
    }

    public void quitToMenu() {
        if (screen == Screen.PLAYING && paused) {
            paused = false;
            menu();
        }
    }

    public void toggleMute() {
        boolean m = !assets.audio.isMuted();
        assets.audio.setMuted(m);
        scores.setMuted(m);
        world.popups.banner(m ? "SOUND OFF" : "SOUND ON", null, Color.web("#cfe8ff"), 0.9);
    }

    public void toggleFps() {
        showFps = !showFps;
    }

    // ------------------------------------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------------------------------------

    public void render(GraphicsContext gc, double canvasW, double canvasH) {
        view.fit(canvasW, canvasH);
        gc.setTransform(1, 0, 0, 1, 0, 0);
        gc.setGlobalAlpha(1);
        gc.setFill(Color.rgb(10, 6, 3));
        gc.fillRect(0, 0, canvasW, canvasH);

        view.setShake(world.camera.shakeX(), world.camera.shakeY());
        view.useShake(true);
        world.renderBackground(gc, view);
        world.renderObjects(gc, view);
        renderScreenTint(gc);
        if (screen == Screen.GAME_OVER) over.renderBackdrop(gc, view);
        world.renderOverlay(gc, view, bladeColor());

        view.useShake(false);
        switch (screen) {
            case MENU:
                menu.render(gc, view, assets.audio.isMuted());
                break;
            case PLAYING:
                double zenLeft = GameMode.ZEN_SECONDS - score.elapsed;
                hud.render(gc, view, mode, score, scores.best(mode), powerTimers, zenLeft);
                break;
            case GAME_OVER:
                over.render(gc, view);
                break;
            default:
                break;
        }
        renderCursor(gc);
        world.camera.renderFlash(gc, view);
        if (paused) renderPause(gc);
        if (showFps) {
            view.base(gc);
            TextFx.drawLeft(gc, String.format("%.0f FPS  •  %d particles", fps, world.particles.count()),
                    12, View.H - 16, Fonts.body(13, true), Color.LIGHTGREEN, Color.BLACK, 3, 0);
        }
        if (fade > 0.001) {
            gc.setTransform(1, 0, 0, 1, 0, 0);
            gc.setGlobalAlpha(fade);
            gc.setFill(Color.rgb(8, 4, 2));
            gc.fillRect(0, 0, canvasW, canvasH);
            gc.setGlobalAlpha(1);
        }
    }

    private Color bladeColor() {
        if (powerTimers[PowerUp.FROST.ordinal()] > 0) return Color.web("#bff4ff");
        if (powerTimers[PowerUp.GOLD.ordinal()] > 0) return Color.web("#ffd75a");
        if (powerTimers[PowerUp.FRENZY.ordinal()] > 0) return Color.web("#ff86c0");
        return BLADE_DEFAULT;
    }

    /** Full-screen mood effects: slow-motion vignette, frost creeping in from the edges, golden glow. */
    private void renderScreenTint(GraphicsContext gc) {
        view.base(gc);
        double slow = world.time.slowAmount();
        double frost = powerTimers[PowerUp.FROST.ordinal()];
        if (slow > 0.01 && frost <= 0) {
            gc.setFill(new RadialGradient(0, 0, View.W / 2, View.H / 2, View.W * 0.7, false, CycleMethod.NO_CYCLE,
                    new Stop(0.45, Color.rgb(0, 0, 0, 0)), new Stop(1, Color.rgb(10, 5, 25, 0.55 * slow))));
            gc.fillRect(-50, -50, View.W + 100, View.H + 100);
        }
        if (frost > 0) {
            double a = Math.min(1, Math.min((PowerUp.FROST.duration - frost) / 0.4, frost / 0.8));
            gc.setGlobalAlpha(MathUtil.clamp01(a) * 0.9);
            gc.drawImage(assets.misc.frost, -20, -20, View.W + 40, View.H + 40);
            gc.setGlobalAlpha(1);
            gc.setFill(Color.rgb(120, 200, 255, 0.07 * MathUtil.clamp01(a)));
            gc.fillRect(-50, -50, View.W + 100, View.H + 100);
        }
        double gold = powerTimers[PowerUp.GOLD.ordinal()];
        if (gold > 0) {
            double a = MathUtil.clamp01(Math.min((PowerUp.GOLD.duration - gold) / 0.4, gold / 0.8));
            double pulse = 0.5 + 0.5 * Math.sin(world.realClock * 4);
            gc.setFill(new RadialGradient(0, 0, View.W / 2, View.H / 2, View.W * 0.68, false, CycleMethod.NO_CYCLE,
                    new Stop(0.6, Color.rgb(255, 200, 60, 0)), new Stop(1, Color.rgb(255, 190, 40, (0.18 + 0.1 * pulse) * a))));
            gc.fillRect(-50, -50, View.W + 100, View.H + 100);
        }
    }

    /** A soft glowing dot follows the pointer while the button is up, hinting where the blade will start. */
    private void renderCursor(GraphicsContext gc) {
        if (world.blade.isDown() || paused) return;
        double x = world.blade.cursorX(), y = world.blade.cursorY();
        if (x < 0 || y < 0 || x > View.W || y > View.H) return;
        view.local(gc, x, y, 0);
        gc.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 255, 255, 0.9)), new Stop(0.3, Color.rgb(170, 220, 255, 0.5)),
                new Stop(1, Color.rgb(140, 200, 255, 0))));
        gc.fillOval(-9, -9, 18, 18);
    }

    private void renderPause(GraphicsContext gc) {
        view.base(gc);
        gc.setFill(Color.rgb(8, 4, 2, 0.6));
        gc.fillRect(-50, -50, View.W + 100, View.H + 100);
        Color outline = Color.rgb(30, 10, 2);
        TextFx.draw(gc, "PAUSED", View.W / 2, View.H / 2 - 40, Fonts.display(96), Color.web("#ffe7b8"), outline, 10, 4);
        TextFx.draw(gc, "Click, Space or Esc to resume   •   Q to quit to menu", View.W / 2, View.H / 2 + 40,
                Fonts.body(20, true), Color.web("#f3dcc0"), outline, 4, 1);
    }
}

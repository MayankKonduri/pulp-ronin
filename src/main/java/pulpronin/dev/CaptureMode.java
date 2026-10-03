package pulpronin.dev;

import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import pulpronin.art.FruitKind;
import pulpronin.core.Game;
import pulpronin.core.World;
import pulpronin.entity.Fruit;
import pulpronin.entity.FruitHalf;
import pulpronin.gfx.Fonts;
import pulpronin.gfx.PngWriter;
import pulpronin.gfx.TextFx;
import pulpronin.gfx.View;
import pulpronin.util.Rng;

import java.nio.file.Path;

/**
 * Developer tool (launch with {@code --capture <folder>}): plays a scripted session with the autopilot on a
 * fixed 60 Hz time step and saves screenshots of the menu, gameplay, an explosion and the results screen,
 * plus a "sprite sheet" of every fruit whole and sliced. Handy for checking visuals without playing.
 */
public final class CaptureMode {
    private static final double DT = 1 / 60.0;

    private final Game game;
    private final Canvas canvas;
    private final Path dir;
    private final Autopilot pilot;
    private double t;
    private int frame;
    private double bombPhaseStart = -1;
    private double resultsAt = -1;
    private double nextShot = 6;
    private int shotIndex;

    public CaptureMode(Game game, Canvas canvas, Path dir) {
        this.game = game;
        this.canvas = canvas;
        this.dir = dir;
        this.pilot = new Autopilot(game.world());
    }

    public void start() {
        Rng.seed(42);
        World.clock = () -> t;
        System.out.println("audio: " + game.world().assets.audio.describe());
        spriteSheet();
        new AnimationTimer() {
            @Override
            public void handle(long now) {
                step();
                if (frame > 60 * 60) {
                    stop();
                    Platform.exit();
                }
            }
        }.start();
    }

    private void step() {
        t += DT;
        frame++;
        pilot.update(t, DT);
        game.update(DT);
        game.render(canvas.getGraphicsContext2D(), canvas.getWidth(), canvas.getHeight());

        if (near(3.0)) shot("01-menu");
        if (near(3.3)) pilot.swipeThrough(View.W / 2 - 215, 478, -0.5, t);
        if (near(3.367)) shot("02a-blade-trail");
        if (near(3.5)) shot("02-menu-slice");
        if (near(5.0)) pilot.enabled = true;
        if (t >= nextShot && t < 24 && game.screen() == Game.Screen.PLAYING) {
            nextShot += 1.7;
            shot(String.format("03-play-%02d", ++shotIndex));
        }
        if (t >= 24 && bombPhaseStart < 0) {
            pilot.hitBombs = true;
            if (game.world().bombs.isEmpty() && near(24.0)) {
                game.world().launchBomb(View.W / 2, View.H + 40, 20, -1150);
            }
            if (game.world().isDetonating()) bombPhaseStart = t;
        }
        if (bombPhaseStart > 0) {
            double bt = t - bombPhaseStart;
            if (Math.abs(bt - 0.4) < DT / 2) shot("04-bomb-freeze");
            if (Math.abs(bt - 0.95) < DT / 2) shot("05-explosion");
            if (Math.abs(bt - 1.4) < DT / 2) shot("06-aftermath");
        }
        if (game.screen() == Game.Screen.GAME_OVER && resultsAt < 0) resultsAt = t;
        if (resultsAt > 0) {
            double rt = t - resultsAt;
            if (Math.abs(rt - 2.6) < DT / 2) shot("07-results");
            if (rt > 3) {
                Platform.exit();
            }
        }
    }

    private boolean near(double time) {
        return Math.abs(t - time) < DT / 2;
    }

    private void shot(String name) {
        try {
            PngWriter.write(canvas.snapshot(null, null), dir.resolve(name + ".png"));
            System.out.println("captured " + name + " (particles=" + game.world().particles.count() + ")");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Every fruit: whole, sliced half showing its face, the half's back, and the raw face texture. */
    private void spriteSheet() {
        Canvas c = new Canvas(View.W, View.H);
        GraphicsContext gc = c.getGraphicsContext2D();
        View v = new View();
        v.fit(View.W, View.H);
        World w = game.world();
        w.renderBackground(gc, v);
        FruitKind[] kinds = FruitKind.values();
        double step = View.W / (kinds.length + 0.5);
        for (int i = 0; i < kinds.length; i++) {
            FruitKind k = kinds[i];
            double x = step * (i + 0.75);
            Fruit f = new Fruit(k, w.assets.sprites(k));
            f.x = x;
            f.y = 110;
            f.rot = 0;
            f.drawShadow(gc, v);
            f.draw(gc, v, 0);
            double[] tilts = {1.25, 0.55, -0.5};
            for (int j = 0; j < tilts.length; j++) {
                Fruit g = new Fruit(k, w.assets.sprites(k));
                g.x = x;
                g.y = 0;
                g.rot = 0.3 * i;
                FruitHalf h = FruitHalf.split(g, 0.35, 0, 0)[0];
                h.x = x;
                h.y = 255 + j * 140;
                h.rot = -0.15 + 0.05 * i;
                h.tilt = tilts[j];
                h.drawShadow(gc, v);
                h.draw(gc, v);
            }
            v.base(gc);
            gc.drawImage(w.assets.sprites(k).face, x - 38, 630, 76, 76);
            TextFx.draw(gc, k.label, x, 175, Fonts.body(11, true), Color.WHITE, Color.BLACK, 3, 0);
        }
        try {
            SnapshotParameters sp = new SnapshotParameters();
            sp.setFill(Color.BLACK);
            PngWriter.write(c.snapshot(sp, null), dir.resolve("00-sprites.png"));
            System.out.println("captured 00-sprites");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

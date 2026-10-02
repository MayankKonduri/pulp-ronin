package pulpronin.dev;

import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.scene.canvas.Canvas;
import pulpronin.core.FramePacer;
import pulpronin.core.Game;
import pulpronin.core.GameMode;
import pulpronin.core.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Developer tool (launch with {@code --benchmark}): the autopilot plays Classic in real time for 25 seconds
 * while frame intervals, the paced simulation steps and CPU time per frame are recorded, then a report is
 * printed.
 */
public final class Benchmark {
    private static final double DURATION = 25;

    private final Game game;
    private final Canvas canvas;
    private final Autopilot pilot;
    private final FramePacer pacer = new FramePacer();
    private final List<Double> intervals = new ArrayList<>();
    private final List<Double> steps = new ArrayList<>();
    private final List<Double> cpu = new ArrayList<>();
    private int maxParticles;
    private int rounds;
    private boolean retrying;

    public Benchmark(Game game, Canvas canvas) {
        this.game = game;
        this.canvas = canvas;
        this.pilot = new Autopilot(game.world());
    }

    public void start() {
        game.play(GameMode.CLASSIC);
        new AnimationTimer() {
            private long last, first;

            @Override
            public void handle(long now) {
                if (first == 0) first = now;
                double raw = last == 0 ? 1 / 60.0 : (now - last) / 1e9;
                last = now;
                double dt = pacer.next(raw);
                double elapsed = (now - first) / 1e9;
                long c0 = System.nanoTime();
                // Keep the bot in gameplay only, and start a new round whenever it loses one.
                pilot.enabled = elapsed > 2 && game.screen() == Game.Screen.PLAYING;
                if (game.screen() == Game.Screen.GAME_OVER && !retrying) {
                    rounds++;
                    retrying = true;
                    game.retry();
                }
                if (game.screen() == Game.Screen.PLAYING) retrying = false;
                pilot.update(World.nowSeconds(), raw);
                game.update(dt);
                game.render(canvas.getGraphicsContext2D(), canvas.getWidth(), canvas.getHeight());
                double cpuMs = (System.nanoTime() - c0) / 1e6;
                if (elapsed > 3) {
                    intervals.add(raw * 1000);
                    steps.add(dt * 1000);
                    cpu.add(cpuMs);
                    maxParticles = Math.max(maxParticles, game.world().particles.count());
                }
                if (elapsed > DURATION) {
                    stop();
                    report();
                    Platform.exit();
                }
            }
        }.start();
    }

    private static double[] stats(List<Double> xs) {
        double sum = 0, max = 0;
        for (double d : xs) {
            sum += d;
            max = Math.max(max, d);
        }
        double mean = sum / xs.size(), var = 0;
        for (double d : xs) var += (d - mean) * (d - mean);
        return new double[]{mean, Math.sqrt(var / xs.size()), max};
    }

    private void report() {
        double[] in = stats(intervals), st = stats(steps), c = stats(cpu);
        List<Double> sorted = new ArrayList<>(intervals);
        Collections.sort(sorted);
        double p99 = sorted.get((int) (sorted.size() * 0.99));
        System.out.printf("frames=%d  avgFPS=%.1f  1%%-low FPS=%.1f  raw interval jitter=%.2f ms  worst=%.1f ms%n",
                intervals.size(), 1000 / in[0], 1000 / p99, in[1], in[2]);
        System.out.printf("paced simulation step: mean=%.2f ms  jitter=%.2f ms  max=%.2f ms%n", st[0], st[1], st[2]);
        System.out.printf("CPU per frame: avg=%.2f ms  max=%.2f ms  maxParticles=%d  canvas=%.0fx%.0f  rounds lost=%d%n",
                c[0], c[2], maxParticles, canvas.getWidth(), canvas.getHeight(), rounds);
    }
}

package pulpronin.fx;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import pulpronin.gfx.View;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * The player's blade: turns raw mouse drag events into cutting segments and draws the glowing trail.
 *
 * <p>Every mouse event while the button is held produces a {@link Segment} from the previous point. The game
 * tests these segments (not just one point per frame) against fruit, so even very fast swipes that cross a
 * fruit between two frames still cut it. The trail is a ribbon built from the recent points: smoothed with a
 * Catmull-Rom spline, tapered from a thin tail to a thick head, and drawn in several layers (wide faint glow,
 * medium glow, white-hot core) to look like a streak of light.
 */
public final class Blade {
    /** Stroke piece between two consecutive pointer samples, in logical coordinates. */
    public static final class Segment {
        public final double x0, y0, x1, y1;
        /** Blade speed over this piece, logical pixels per second. */
        public final double speed;

        Segment(double x0, double y0, double x1, double y1, double speed) {
            this.x0 = x0;
            this.y0 = y0;
            this.x1 = x1;
            this.y1 = y1;
            this.speed = speed;
        }
    }

    /** Minimum speed for the blade to cut (stops "slicing" by slowly dragging over a fruit). */
    public static final double CUT_SPEED = 220;
    private static final double TRAIL_LIFE = 0.13;

    private final ArrayDeque<double[]> trail = new ArrayDeque<>();
    private final ArrayList<Segment> segments = new ArrayList<>();
    private boolean down;
    private double lastX, lastY, lastT;
    private double speed;
    private double dirX = 1, dirY = 0;
    private double velX, velY;
    private double cursorX = -100, cursorY = -100;
    private int strokeId;

    public void press(double x, double y, double t) {
        down = true;
        strokeId++;
        trail.clear();
        trail.addLast(new double[]{x, y, t});
        lastX = x;
        lastY = y;
        lastT = t;
        speed = 0;
        velX = velY = 0;
        cursorX = x;
        cursorY = y;
    }

    public void drag(double x, double y, double t) {
        cursorX = x;
        cursorY = y;
        if (!down) return;
        double dx = x - lastX, dy = y - lastY;
        double dist = Math.hypot(dx, dy);
        if (dist < 0.5) return;
        double dt = Math.max(0.004, t - lastT);
        double segSpeed = dist / dt;
        segments.add(new Segment(lastX, lastY, x, y, segSpeed));
        // Smoothed direction and velocity give a stable cut angle even for jittery input.
        double k = Math.min(1, dist / 25);
        dirX = dirX * (1 - k) + dx / dist * k;
        dirY = dirY * (1 - k) + dy / dist * k;
        double dl = Math.hypot(dirX, dirY);
        if (dl > 1e-6) {
            dirX /= dl;
            dirY /= dl;
        }
        speed = speed * 0.6 + segSpeed * 0.4;
        velX = velX * 0.6 + dx / dt * 0.4;
        velY = velY * 0.6 + dy / dt * 0.4;
        trail.addLast(new double[]{x, y, t});
        lastX = x;
        lastY = y;
        lastT = t;
    }

    public void move(double x, double y) {
        cursorX = x;
        cursorY = y;
    }

    public void release() {
        down = false;
    }

    public boolean isDown() {
        return down;
    }

    /** Identifies the current continuous stroke (used to count combos). */
    public int strokeId() {
        return strokeId;
    }

    /** Segments produced since the last call; the caller must process them before {@link #clearSegments()}. */
    public List<Segment> segments() {
        return segments;
    }

    public void clearSegments() {
        segments.clear();
    }

    public double speed() {
        return speed;
    }

    public double cutAngle() {
        return Math.atan2(dirY, dirX);
    }

    public double velX() {
        return velX;
    }

    public double velY() {
        return velY;
    }

    public double cursorX() {
        return cursorX;
    }

    public double cursorY() {
        return cursorY;
    }

    /** Drops trail points older than the trail lifetime; the trail shrinks away after the button is released. */
    public void update(double now) {
        double life = down ? TRAIL_LIFE : TRAIL_LIFE * 0.6;
        while (trail.size() > 1 && now - trail.peekFirst()[2] > life) trail.pollFirst();
        if (!down && !trail.isEmpty() && now - trail.peekLast()[2] > life) trail.clear();
        if (down && now - lastT > 0.05) {
            speed *= 0.5;
            velX *= 0.5;
            velY *= 0.5;
        }
    }

    public void reset() {
        trail.clear();
        segments.clear();
        down = false;
        speed = 0;
    }

    // ------------------------------------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------------------------------------

    public void render(GraphicsContext gc, View v, double now, Color glow) {
        int n = trail.size();
        if (n < 2) return;
        double[][] pts = trail.toArray(new double[0][]);
        int sub = 4;
        int m = (n - 1) * sub + 1;
        double[] sx = new double[m], sy = new double[m], st = new double[m];
        int idx = 0;
        for (int i = 0; i < n - 1; i++) {
            double[] p0 = pts[Math.max(0, i - 1)], p1 = pts[i], p2 = pts[i + 1], p3 = pts[Math.min(n - 1, i + 2)];
            for (int k = 0; k < sub; k++) {
                double t = k / (double) sub;
                sx[idx] = catmull(p0[0], p1[0], p2[0], p3[0], t);
                sy[idx] = catmull(p0[1], p1[1], p2[1], p3[1], t);
                st[idx] = p1[2] + (p2[2] - p1[2]) * t;
                idx++;
            }
        }
        sx[idx] = pts[n - 1][0];
        sy[idx] = pts[n - 1][1];
        st[idx] = pts[n - 1][2];

        double speedBoost = Math.min(1, speed / 2200);
        double maxW = 6.5 + 5 * speedBoost;
        double[] w = new double[m], nx = new double[m], ny = new double[m];
        double pnx = 0, pny = 1;
        for (int j = 0; j < m; j++) {
            double f = j / (double) (m - 1);
            double life = 1 - (now - st[j]) / TRAIL_LIFE;
            w[j] = maxW * Math.pow(f, 0.75) * Math.max(0, Math.min(1, life * 1.6 + 0.2));
            double dx = sx[Math.min(m - 1, j + 1)] - sx[Math.max(0, j - 1)];
            double dy = sy[Math.min(m - 1, j + 1)] - sy[Math.max(0, j - 1)];
            double len = Math.hypot(dx, dy);
            if (len > 1e-6) {
                pnx = -dy / len;
                pny = dx / len;
            }
            nx[j] = pnx;
            ny[j] = pny;
        }
        if (w[m - 1] < 0.3) return;

        v.base(gc);
        double[] px = new double[m * 2], py = new double[m * 2];
        double[][] layers = {{3.6, 0.10}, {2.0, 0.24}, {1.0, 0.9}, {0.45, 1.0}};
        for (int li = 0; li < layers.length; li++) {
            double ws = layers[li][0];
            for (int j = 0; j < m; j++) {
                double hw = w[j] * ws / 2;
                px[j] = sx[j] + nx[j] * hw;
                py[j] = sy[j] + ny[j] * hw;
                px[m * 2 - 1 - j] = sx[j] - nx[j] * hw;
                py[m * 2 - 1 - j] = sy[j] - ny[j] * hw;
            }
            Color c = li < 2 ? glow : (li == 2 ? glow.interpolate(Color.WHITE, 0.75) : Color.WHITE);
            gc.setGlobalAlpha(layers[li][1]);
            gc.setFill(c);
            gc.fillPolygon(px, py, m * 2);
            double hr = w[m - 1] * ws / 2;
            gc.fillOval(sx[m - 1] - hr, sy[m - 1] - hr, hr * 2, hr * 2);
        }
        gc.setGlobalAlpha(1);
    }

    private static double catmull(double p0, double p1, double p2, double p3, double t) {
        double t2 = t * t, t3 = t2 * t;
        return 0.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3);
    }
}

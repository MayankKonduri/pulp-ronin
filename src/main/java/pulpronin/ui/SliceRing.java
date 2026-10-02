package pulpronin.ui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.ArcType;
import pulpronin.art.FruitKind;
import pulpronin.core.World;
import pulpronin.entity.Bomb;
import pulpronin.entity.Fruit;
import pulpronin.fx.Blade;
import pulpronin.gfx.Fonts;
import pulpronin.gfx.TextFx;
import pulpronin.gfx.View;
import pulpronin.util.MathUtil;

import java.util.List;

/**
 * A menu button you activate by slicing it: a fruit (or a bomb) floating in a decorated ring with its label
 * bent around the rim. Slicing the fruit cuts it in half with full juice effects and triggers the option.
 */
public final class SliceRing {
    private static final Color BAND = Color.rgb(18, 9, 4, 0.58);
    private static final Color GOLD = Color.rgb(255, 214, 140, 0.9);
    private static final Color GOLD_DIM = Color.rgb(255, 214, 140, 0.45);
    private static final Color CREAM = Color.web("#fff1d6");
    private static final Color OUTLINE = Color.rgb(30, 10, 2);

    private final World world;
    private final FruitKind kind;
    private final String label;
    public String sub = "";
    public final double x, y, radius;
    private final Fruit fruit;
    private final Bomb bomb;
    private double t;
    private double appear;
    private double delay;
    private boolean sliced;
    private double slicedT;
    private double hitAngle;

    /** @param kind fruit to show, or null for a bomb */
    public SliceRing(World world, FruitKind kind, String label, double x, double y, double radius) {
        this.world = world;
        this.kind = kind;
        this.label = label;
        this.x = x;
        this.y = y;
        this.radius = radius;
        if (kind != null) {
            fruit = new Fruit(kind, world.assets.sprites(kind));
            fruit.spin = 0.7;
            bomb = null;
        } else {
            fruit = null;
            bomb = new Bomb();
            bomb.spin = 0.3;
        }
        reset(0);
    }

    /** Re-arms the ring; it pops in after {@code delay} seconds. */
    public void reset(double delay) {
        this.delay = delay;
        sliced = false;
        slicedT = 0;
        appear = 0;
        t = 0;
    }

    public boolean isSliced() {
        return sliced;
    }

    public double slicedTime() {
        return slicedT;
    }

    public void update(double dt) {
        t += dt;
        if (delay > 0) {
            delay -= dt;
            return;
        }
        if (sliced) {
            slicedT += dt;
            appear = Math.max(0, appear - dt * 2.5);
        } else {
            appear = Math.min(1, appear + dt * 2.2);
        }
        double bob = Math.sin(t * 1.7 + x * 0.01) * 5;
        if (fruit != null) {
            fruit.x = x;
            fruit.y = y + bob;
            fruit.rot += fruit.spin * dt;
        } else {
            bomb.x = x;
            bomb.y = y + bob;
            bomb.rot = Math.sin(t * 1.3) * 0.25;
        }
    }

    /** Checks the blade segments of this frame; returns true when the ring's fruit gets cut. */
    public boolean test(List<Blade.Segment> segments) {
        if (sliced || appear < 0.6) return false;
        double cx = fruit != null ? fruit.x : bomb.x, cy = fruit != null ? fruit.y : bomb.y;
        double hr = fruit != null ? fruit.hitRadius() : bomb.hitRadius();
        for (Blade.Segment s : segments) {
            if (s.speed < Blade.CUT_SPEED) continue;
            if (MathUtil.distPointSegment(cx, cy, s.x0, s.y0, s.x1, s.y1) < hr) {
                hitAngle = Math.atan2(s.y1 - s.y0, s.x1 - s.x0);
                return true;
            }
        }
        return false;
    }

    /** Keyboard shortcut path: slice as if the blade crossed at the given angle. */
    public void slice(double angle) {
        hitAngle = angle;
        slice();
    }

    public boolean isReady() {
        return !sliced && appear > 0.6;
    }

    /** Cuts the fruit (or blows up the bomb) with full effects. */
    public void slice() {
        sliced = true;
        slicedT = 0;
        if (fruit != null) {
            fruit.vx = Math.cos(hitAngle) * 60;
            fruit.vy = -120;
            world.cut(fruit, hitAngle);
        } else {
            world.particles.sparks(bomb.x, bomb.y, 50, 200, 700, 0, Math.PI, 0.8, 2.2);
            world.particles.smoke(bomb.x, bomb.y, 14, 70, 40);
            world.particles.ring(bomb.x, bomb.y, 220, Color.web("#ffd28a"), 0.45);
            world.camera.addTrauma(0.7);
            world.camera.flash(0.8, Color.WHITE, 1.8);
            world.assets.audio.explosion(bomb.x);
        }
    }

    public void render(GraphicsContext gc, View v) {
        if (appear <= 0.001) return;
        double s = sliced ? 1 + slicedT * 0.6 : MathUtil.easeOutBack(appear);
        double alpha = MathUtil.clamp01(appear * 1.4);
        double R = radius;
        gc.setGlobalAlpha(alpha);

        v.local(gc, x, y, 0, s, s);
        gc.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 200, 120, 0.28)), new Stop(1, Color.rgb(255, 160, 80, 0))));
        gc.fillOval(-R, -R, R * 2, R * 2);
        gc.setStroke(BAND);
        gc.setLineWidth(26);
        gc.strokeOval(-(R - 13), -(R - 13), (R - 13) * 2, (R - 13) * 2);
        gc.setStroke(GOLD);
        gc.setLineWidth(2);
        gc.strokeOval(-R, -R, R * 2, R * 2);
        gc.setLineWidth(1.2);
        gc.strokeOval(-(R - 26), -(R - 26), (R - 26) * 2, (R - 26) * 2);

        v.local(gc, x, y, t * 0.45, s, s);
        gc.setStroke(GOLD_DIM);
        gc.setLineWidth(3);
        double rr = R + 9;
        for (int i = 0; i < 18; i++) {
            gc.strokeArc(-rr, -rr, rr * 2, rr * 2, i * 20, 9, ArcType.OPEN);
        }

        if (!sliced) {
            double fs = Math.max(14, R * 0.2);
            // The bomb's fuse pokes up through the top of the ring, so its label runs along the bottom.
            boolean top = kind != null;
            TextFx.arcText(gc, v, x, y, label, R - 13, top, Fonts.display(fs), CREAM, OUTLINE, 3, 2.5);
            if (top && sub != null && !sub.isEmpty()) {
                TextFx.arcText(gc, v, x, y, sub, R - 13, false, Fonts.body(Math.max(11, R * 0.13), true),
                        GOLD, OUTLINE, 2.5, 1.5);
            }
            if (fruit != null) {
                fruit.drawShadow(gc, v);
                fruit.draw(gc, v, world.realClock);
            } else {
                bomb.drawShadow(gc, v);
                bomb.draw(gc, v, world.assets.bomb, world.realClock);
            }
        }
        gc.setGlobalAlpha(1);
    }
}

package pulpronin.entity;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import pulpronin.art.FruitKind;
import pulpronin.art.FruitSprites;
import pulpronin.gfx.Shading;
import pulpronin.gfx.View;

/**
 * A whole, unsliced fruit in flight.
 *
 * <p>Rendering layers: (power-up aura) -> pre-rendered textured sprite rotated with the fruit -> live shadow-side
 * gradient in the fruit's frame -> screen-aligned specular highlight. The drop shadow is drawn separately so all
 * shadows can go underneath all objects.
 */
public final class Fruit extends Body {
    public final FruitKind kind;
    public final FruitSprites art;
    /** Fruits from Frenzy flurries (and menu props) do not cost a life when missed. */
    public boolean noPenalty;
    /** Becomes true once the fruit has risen into view; only then can it be "missed". */
    public boolean entered;
    public double age;

    public Fruit(FruitKind kind, FruitSprites art) {
        this.kind = kind;
        this.art = art;
    }

    public double hitRadius() {
        return kind.hitRadius();
    }

    public void drawShadow(GraphicsContext gc, View v) {
        v.local(gc, x + View.SHADOW_DX, y + View.SHADOW_DY, rot);
        gc.setFill(Shading.softShadow(0.40));
        double rx = kind.rx * 1.08, ry = kind.ry * 1.08;
        gc.fillOval(-rx, -ry, rx * 2, ry * 2);
    }

    public void draw(GraphicsContext gc, View v, double time) {
        if (kind.powerUp != null) drawAura(gc, v, time);
        double s = art.skinSize;
        v.local(gc, x, y, rot);
        gc.drawImage(art.skin, -s / 2, -s / 2, s, s);
        double r = kind.maxRadius();
        gc.setFill(Shading.shade(View.lightLocalX(rot), View.lightLocalY(rot), r, 1.0));
        gc.fillOval(-kind.rx + 0.5, -kind.ry + 0.5, kind.rx * 2 - 1, kind.ry * 2 - 1);
        Shading.specular(gc, v, x, y, Math.min(kind.rx, kind.ry), kind.specAlpha, kind.specSize, kind.sheenAlpha);
    }

    /** Pulsing coloured halo that marks power-up fruits. */
    private void drawAura(GraphicsContext gc, View v, double time) {
        Color c = kind.powerUp.color;
        double pulse = 0.5 + 0.5 * Math.sin(time * 6 + x * 0.01);
        double r = kind.maxRadius() * (1.75 + 0.15 * pulse);
        v.local(gc, x, y, 0);
        gc.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.color(c.getRed(), c.getGreen(), c.getBlue(), 0.55 + 0.2 * pulse)),
                new Stop(0.45, Color.color(c.getRed(), c.getGreen(), c.getBlue(), 0.25)),
                new Stop(1, Color.color(c.getRed(), c.getGreen(), c.getBlue(), 0))));
        gc.fillOval(-r, -r, r * 2, r * 2);
        // Rotating rays.
        gc.setFill(Color.color(c.getRed(), c.getGreen(), c.getBlue(), 0.16 + 0.1 * pulse));
        for (int i = 0; i < 8; i++) {
            double a = time * 0.8 + i * Math.PI / 4;
            double a1 = a - 0.09, a2 = a + 0.09;
            gc.fillPolygon(new double[]{0, Math.cos(a1) * r * 1.15, Math.cos(a2) * r * 1.15},
                    new double[]{0, Math.sin(a1) * r * 1.15, Math.sin(a2) * r * 1.15}, 3);
        }
    }
}

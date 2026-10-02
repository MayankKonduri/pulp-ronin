package pulpronin.entity;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import pulpronin.art.BombArt;
import pulpronin.gfx.Shading;
import pulpronin.gfx.View;

/**
 * A bomb. It flies like a fruit but must be avoided: a pulsing red aura, glowing cracks and a sparking fuse
 * make it unmistakable even in a crowded wave.
 */
public final class Bomb extends Body {
    public static final double R = BombArt.R;
    public boolean entered;
    public double age;
    public double sparkTimer;

    public double hitRadius() {
        return R * 0.92;
    }

    public double fuseTipX(BombArt art) {
        return x + Math.cos(rot) * art.fuseTipX - Math.sin(rot) * art.fuseTipY;
    }

    public double fuseTipY(BombArt art) {
        return y + Math.sin(rot) * art.fuseTipX + Math.cos(rot) * art.fuseTipY;
    }

    public void drawShadow(GraphicsContext gc, View v) {
        v.local(gc, x + View.SHADOW_DX, y + View.SHADOW_DY, 0);
        gc.setFill(Shading.softShadow(0.45));
        gc.fillOval(-R * 1.1, -R * 1.1, R * 2.2, R * 2.2);
    }

    public void draw(GraphicsContext gc, View v, BombArt art, double time) {
        double pulse = 0.5 + 0.5 * Math.sin(time * 9 + x * 0.02);
        // Danger aura.
        v.local(gc, x, y, 0);
        double ar = R * (2.0 + 0.2 * pulse);
        gc.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 40, 20, 0.30 + 0.2 * pulse)),
                new Stop(0.5, Color.rgb(200, 20, 10, 0.16)),
                new Stop(1, Color.rgb(160, 0, 0, 0))));
        gc.fillOval(-ar, -ar, ar * 2, ar * 2);

        double s = art.size;
        v.local(gc, x, y, rot);
        gc.drawImage(art.body, -s / 2, -s / 2, s, s);
        gc.setGlobalAlpha(0.45 + 0.55 * pulse);
        gc.drawImage(art.cracks, -s / 2, -s / 2, s, s);
        gc.setGlobalAlpha(1);
        gc.setFill(Shading.shade(View.lightLocalX(rot), View.lightLocalY(rot), R, 1.15));
        gc.fillOval(-R, -R, R * 2, R * 2);
        Shading.specular(gc, v, x, y, R, 0.95, 0.2, 0.22);

        // Burning fuse tip.
        double tx = fuseTipX(art), ty = fuseTipY(art);
        double fr = 8 + 4 * Math.sin(time * 37 + y);
        v.local(gc, tx, ty, 0);
        gc.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 255, 220, 1)), new Stop(0.25, Color.rgb(255, 210, 90, 0.9)),
                new Stop(0.6, Color.rgb(255, 110, 20, 0.35)), new Stop(1, Color.rgb(255, 60, 0, 0))));
        gc.fillOval(-fr, -fr, fr * 2, fr * 2);
    }
}

package pulpronin.art;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import pulpronin.gfx.Noise;

import static pulpronin.gfx.Argb.hex;
import static pulpronin.gfx.Argb.lighten;
import static pulpronin.gfx.Argb.mix;
import static pulpronin.gfx.Argb.scale;
import static pulpronin.util.MathUtil.clamp01;
import static pulpronin.util.MathUtil.smoothstep;

/**
 * Stone fruit: peaches (velvety blush), plums (deep purple with a dusty bloom) and the icy Frost Plum
 * power-up. All have a suture crease on the skin and a wrinkled stone in the middle of the cut face.
 */
final class StoneFruitArtist extends FruitArtist {
    private enum Style { PEACH, PLUM, FROST }

    private final Style style;

    private StoneFruitArtist(Style style) {
        this.style = style;
    }

    static StoneFruitArtist peach() {
        return new StoneFruitArtist(Style.PEACH);
    }

    static StoneFruitArtist plum() {
        return new StoneFruitArtist(Style.PLUM);
    }

    static StoneFruitArtist frost() {
        return new StoneFruitArtist(Style.FROST);
    }

    @Override
    public double shape(FruitKind k, double x, double y) {
        double dip = 0.05 * Math.exp(-sq(x / (k.rx * 0.25)));
        double ryEff = y < 0 ? k.ry * (1 - dip) : k.ry;
        double u = x / k.rx, v = y / ryEff;
        return Math.sqrt(u * u + v * v);
    }

    @Override
    public double padding() {
        return style == Style.PEACH ? 26 : 18;
    }

    @Override
    public int skin(FruitKind k, double x, double y, double u, double v, double nz) {
        int c;
        double[] cell = cell();
        switch (style) {
            case PEACH: {
                double b = smoothstep(0.25, 0.85, 0.5 + 0.55 * Noise.fbm(x * 0.028 + 5, y * 0.028, 4) + 0.3 * u - 0.2 * v);
                c = mix(hex(0xf6bd62), hex(0xd23f3a), b);
                Noise.worley(x * 0.7, y * 0.7, 13, cell);
                if (cell[0] < 0.14 && cell[2] < 0.5) c = mix(c, hex(0xb22a2a), 0.45 * (1 - b) * (1 - cell[0] / 0.14));
                c = scale(c, 0.96 + 0.06 * Noise.perlin(x * 1.6, y * 1.6));
                // Velvet fuzz brightens the rim.
                c = mix(c, hex(0xffd9b8), Math.pow(1 - nz, 2.5) * 0.35);
                break;
            }
            case PLUM: {
                c = mix(hex(0x2a0a2f), hex(0x6a2366), 0.5 + 0.5 * Noise.fbm(x * 0.04, y * 0.04, 4));
                double haze = smoothstep(0.1, 0.7, 0.5 + 0.6 * Noise.fbm(x * 0.05 + 9, y * 0.05, 4));
                c = mix(c, hex(0x9a86b2), haze * 0.32);
                Noise.worley(x * 0.8, y * 0.8, 17, cell);
                if (cell[0] < 0.1 && cell[2] < 0.35) c = lighten(c, 0.18);
                break;
            }
            default: {
                c = mix(hex(0x1c5fb0), hex(0x49a9ee), 0.5 + 0.5 * Noise.fbm(x * 0.04, y * 0.04, 4));
                double ice = Noise.ridged(x * 0.07, y * 0.07, 4);
                c = mix(c, hex(0xeefaff), clamp01((ice - 0.72) * 3.2));
                double h = Noise.hash((int) Math.floor(x * 1.5), (int) Math.floor(y * 1.5), 9);
                if (h > 0.985) c = hex(0xffffff);
                c = mix(c, hex(0xc9f0ff), Math.pow(1 - nz, 2) * 0.35);
                break;
            }
        }
        // Suture: the shallow groove running from stem to tip.
        double xs = k.rx * (0.30 + 0.12 * v * v);
        double cover = Math.sqrt(Math.max(0, 1 - v * v));
        double groove = Math.exp(-sq((x - xs) / (k.rx * 0.05))) * cover;
        double lip = Math.exp(-sq((x - xs + k.rx * 0.07) / (k.rx * 0.045))) * cover;
        c = scale(c, 1 - 0.28 * groove);
        c = lighten(c, 0.08 * lip);
        return c;
    }

    @Override
    public void decorateSkin(GraphicsContext g, FruitKind k) {
        double sy = -k.ry * 0.9;
        g.setLineCap(StrokeLineCap.ROUND);
        Color stem = style == Style.FROST ? Color.web("#d8f3ff") : Color.web("#5b3a1a");
        g.setStroke(stem);
        g.setLineWidth(style == Style.PEACH ? 3.2 : 2.2);
        g.beginPath();
        g.moveTo(0, sy);
        g.quadraticCurveTo(-1, sy - 6, 2, sy - 10);
        g.stroke();
        if (style == Style.PEACH) {
            double bx = 1, by = sy - 7, tx = -24, ty = sy - 16;
            g.setFill(new LinearGradient(bx, by, tx, ty, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web("#2f6b1f")), new Stop(1, Color.web("#7fb646"))));
            g.beginPath();
            g.moveTo(bx, by);
            g.bezierCurveTo(bx - 7, by - 9, tx + 9, ty - 5, tx, ty);
            g.bezierCurveTo(tx + 8, ty + 7, bx - 9, by + 5, bx, by);
            g.closePath();
            g.fill();
            g.setStroke(Color.rgb(210, 240, 170, 0.55));
            g.setLineWidth(0.7);
            g.beginPath();
            g.moveTo(bx - 1, by);
            g.quadraticCurveTo((bx + tx) / 2, (by + ty) / 2 - 2.5, tx + 1, ty + 0.5);
            g.stroke();
        }
    }

    @Override
    public int face(FruitKind k, double x, double y, double r, double ang) {
        int skinC, fleshOuter, fleshInner, underSkin, pitA, pitB;
        double prx, pry;
        switch (style) {
            case PEACH:
                skinC = hex(0xd2483a); fleshOuter = hex(0xf9bf54); fleshInner = hex(0xf5a73c);
                underSkin = hex(0xe8743a); pitA = hex(0x8b4a2b); pitB = hex(0x55290f);
                prx = 0.28; pry = 0.38;
                break;
            case PLUM:
                skinC = hex(0x3d0f40); fleshOuter = hex(0xf2c64a); fleshInner = hex(0xeeb43a);
                underSkin = hex(0xc0392b); pitA = hex(0x9a6a3c); pitB = hex(0x5c3a1c);
                prx = 0.20; pry = 0.28;
                break;
            default:
                skinC = hex(0x2a7fd0); fleshOuter = hex(0xe8f8ff); fleshInner = hex(0xd2f1ff);
                underSkin = hex(0x7cc6f2); pitA = hex(0xbfe9ff); pitB = hex(0x6fb9e8);
                prx = 0.22; pry = 0.30;
                break;
        }
        if (r > 0.975) return skinC;
        int c = mix(fleshInner, fleshOuter, smoothstep(0.2, 0.8, r));
        c = mix(c, underSkin, smoothstep(0.8, 0.975, r) * 0.65);
        if (style == Style.PEACH) {
            // Red fibres radiating from around the stone.
            double rf = 1 - smoothstep(0.32, 0.6, r);
            double streak = Math.max(0, Noise.perlin(ang * 28, r * 4));
            c = mix(c, hex(0xd4492f), clamp01(rf * (0.45 + streak)));
        } else if (style == Style.FROST) {
            double ice = Noise.ridged(x * 4, y * 4, 3);
            c = mix(c, hex(0xffffff), clamp01((ice - 0.7) * 2.5));
        }
        c = scale(c, 0.97 + 0.05 * Noise.perlin(x * 30, y * 30));
        // The stone (pit) with ridged wrinkles.
        double pd = Math.sqrt(sq(x / prx) + sq((y - 0.02) / pry));
        if (pd < 1) {
            double wr = Noise.ridged(x * 9, y * 9, 3);
            int p = mix(pitB, pitA, wr);
            p = scale(p, 0.65 + 0.45 * Math.sqrt(1 - pd * pd));
            if (style == Style.FROST) p = mix(p, hex(0xffffff), clamp01((wr - 0.75) * 3));
            return p;
        }
        if (pd < 1.14) {
            c = mix(c, style == Style.FROST ? hex(0x9fd8f5) : hex(0xb5452c), (1 - (pd - 1) / 0.14) * 0.55);
        }
        return c;
    }
}

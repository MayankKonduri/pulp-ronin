package pulpronin.audio;

import java.util.Random;

import static pulpronin.audio.Synth.SR;

/**
 * Every sound effect in the game, synthesised once at start-up. No audio files are used.
 */
final class SoundBank {
    /** Japanese "In" pentatonic scale (D Eb G A Bb) over two octaves, for the koto plucks. */
    static final double[] SCALE = {293.66, 311.13, 392.00, 440.00, 466.16, 587.33, 622.25, 783.99, 880.00, 932.33};

    final float[][] swooshes = new float[4][];
    final float[][] slices = new float[3][];
    final float[] fuse;
    final float[] bombToss;
    final float[] explosion;
    final float[] tension;
    final float[] launch;
    final float[] chime;
    final float[] lifeLost;
    final float[] gong;
    final float[] taiko;
    final float[][] koto = new float[SCALE.length][];
    final float[] frost;
    final float[] coin;
    final float[] tick;

    SoundBank() {
        Random rnd = new Random(1234);
        for (int i = 0; i < swooshes.length; i++) {
            swooshes[i] = swoosh(rnd, 0.20 + i * 0.035, 500 + i * 120, 3200 + i * 500);
        }
        for (int i = 0; i < slices.length; i++) slices[i] = slice(rnd, i);
        fuse = fuse(rnd);
        bombToss = bombToss(rnd);
        explosion = explosion(rnd);
        tension = tension(rnd);
        launch = launch(rnd);
        chime = Synth.bell(1.6, 880, new double[]{1, 2.0, 2.76, 4.07, 5.4}, new double[]{1, 0.45, 0.32, 0.18, 0.1},
                new double[]{1.1, 0.7, 0.45, 0.3, 0.2}, 0.002);
        Synth.normalize(chime, 0.6);
        lifeLost = lifeLost();
        gong = gong(rnd);
        taiko = taiko(rnd);
        for (int i = 0; i < SCALE.length; i++) {
            float[] a = Synth.pluck(SCALE[i], 2.4, 0.9965, 100 + i);
            float[] b = Synth.pluck(SCALE[i] * 1.0035, 2.4, 0.996, 200 + i);
            for (int j = 0; j < a.length; j++) a[j] = a[j] * 0.65f + b[j] * 0.45f;
            Synth.fadeEdges(a, 0.001, 0.2);
            Synth.normalize(a, 0.7);
            koto[i] = a;
        }
        frost = frost(rnd);
        coin = coin();
        tick = Synth.sweepSine(0.03, 2200, 1800, 0.01, 0.006);
        Synth.normalize(tick, 0.4);
    }

    /** Blade swing: band-passed noise whose centre frequency rises and falls with the swing. */
    private static float[] swoosh(Random rnd, double dur, double fLo, double fHi) {
        float[] b = Synth.buffer(dur);
        Synth.Svf f = new Synth.Svf();
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) b.length;
            double env = Math.pow(Math.sin(Math.PI * Math.pow(t, 0.7)), 2);
            double fc = fLo + (fHi - fLo) * Math.sin(Math.PI * Math.pow(t, 0.8));
            f.process(rnd.nextDouble() * 2 - 1, fc, 0.9);
            b[i] = (float) ((f.band + f.low * 0.2) * env);
        }
        Synth.normalize(b, 0.75);
        return b;
    }

    /** Fruit cut: a crisp blade "shk", a wet low-passed splat, a soft thunk and a few juicy bubbles. */
    private static float[] slice(Random rnd, int variant) {
        float[] b = Synth.buffer(0.5);
        Synth.Svf hp = new Synth.Svf(), lp = new Synth.Svf();
        double phase = 0;
        double thunkF = 150 + variant * 20;
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) SR;
            double n = rnd.nextDouble() * 2 - 1;
            hp.process(n, 5200, 0.8);
            double shk = hp.high * Math.exp(-t / 0.011) * 0.9;
            lp.process(n, 2800 * Math.exp(-t / 0.05) + 260, 0.7);
            double splat = lp.low * (1 - Math.exp(-t / 0.003)) * Math.exp(-t / 0.075) * 1.4;
            double f = thunkF * Math.exp(-t / 0.05) + 70;
            phase += 2 * Math.PI * f / SR;
            double thunk = Math.sin(phase) * Math.exp(-t / 0.06) * 0.5;
            b[i] = (float) (shk + splat + thunk);
        }
        int bubbles = 5 + rnd.nextInt(4);
        for (int k = 0; k < bubbles; k++) {
            double start = 0.02 + rnd.nextDouble() * 0.22;
            double dur = 0.025 + rnd.nextDouble() * 0.035;
            double f0 = 700 + rnd.nextDouble() * 900;
            float[] blip = Synth.sweepSine(dur, f0, f0 * 0.5, dur * 0.6, dur * 0.35);
            Synth.add(b, blip, start, 0.12 + rnd.nextDouble() * 0.16);
        }
        Synth.fadeEdges(b, 0.0005, 0.05);
        Synth.normalize(b, 0.85);
        return b;
    }

    /** Looping fuse: hiss plus random crackles. The end is cross-faded into the start for a seamless loop. */
    private static float[] fuse(Random rnd) {
        double dur = 1.2, xf = 0.1;
        float[] raw = Synth.buffer(dur + xf);
        Synth.Svf hiss = new Synth.Svf(), crack = new Synth.Svf();
        double click = 0;
        for (int i = 0; i < raw.length; i++) {
            double t = i / (double) SR;
            double n = rnd.nextDouble() * 2 - 1;
            hiss.process(n, 5200, 0.7);
            if (rnd.nextDouble() < 0.0016) click = 0.4 + rnd.nextDouble() * 0.6;
            click *= Math.exp(-1.0 / (0.002 * SR));
            crack.process(n * click, 2600, 0.6);
            raw[i] = (float) (hiss.band * 0.18 * (0.7 + 0.3 * Math.sin(2 * Math.PI * 3 * t)) + crack.high * 0.9);
        }
        int n = (int) (dur * SR), x = (int) (xf * SR);
        float[] b = new float[n];
        System.arraycopy(raw, 0, b, 0, n);
        for (int i = 0; i < x; i++) {
            float w = i / (float) x;
            b[i] = b[i] * w + raw[n + i] * (1 - w);
        }
        Synth.normalize(b, 0.5);
        return b;
    }

    /** A bomb being tossed: a rising whoosh with sizzling ignition crackles. */
    private static float[] bombToss(Random rnd) {
        float[] b = Synth.buffer(0.45);
        Synth.Svf f = new Synth.Svf();
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) b.length;
            f.process(rnd.nextDouble() * 2 - 1, 400 + 2600 * t * t, 0.8);
            double crackle = rnd.nextDouble() < 0.004 ? (rnd.nextDouble() - 0.5) * 2 : 0;
            b[i] = (float) (f.band * Math.sin(Math.PI * t) + crackle * 0.6 * (1 - t));
        }
        Synth.normalize(b, 0.6);
        return b;
    }

    /** Explosion: sharp crack, filtered noise boom with a falling cutoff, sub-bass drop and debris crackles. */
    private static float[] explosion(Random rnd) {
        float[] b = Synth.buffer(2.8);
        Synth.Svf boom = new Synth.Svf(), rumble = new Synth.Svf(), deb = new Synth.Svf();
        double phase = 0, click = 0;
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) SR;
            double n = rnd.nextDouble() * 2 - 1;
            double crack = t < 0.05 ? n * Math.exp(-t / 0.008) : 0;
            boom.process(n, 80 + 1500 * Math.exp(-t / 0.12), 0.6);
            double bm = boom.low * (1 - Math.exp(-t / 0.004)) * Math.exp(-t / 0.55) * 1.6;
            double f = 28 + 60 * Math.exp(-t / 0.18);
            phase += 2 * Math.PI * f / SR;
            double sub = Math.sin(phase) * Math.exp(-t / 0.7) * 0.9 * Math.min(1, t / 0.003);
            rumble.process(n, 140, 0.5);
            double rm = rumble.low * Math.exp(-t / 1.1) * 0.9;
            double density = 0.004 * Math.exp(-t / 0.6);
            if (rnd.nextDouble() < density) click = 0.3 + rnd.nextDouble() * 0.7;
            click *= Math.exp(-1.0 / (0.003 * SR));
            deb.process(n * click, 1800, 0.7);
            b[i] = (float) (crack + bm + sub + rm + deb.band * 0.5);
        }
        Synth.fadeEdges(b, 0.0002, 0.3);
        Synth.normalize(b, 1.0);
        return b;
    }

    /** Rising whine while time freezes before a bomb goes off. */
    private static float[] tension(Random rnd) {
        double dur = 0.95;
        float[] b = Synth.buffer(dur);
        Synth.Svf f = new Synth.Svf();
        double phase = 0;
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) SR, u = t / dur;
            f.process(rnd.nextDouble() * 2 - 1, 300 + 3200 * u * u, 1.0);
            double riser = f.band * u * u * 0.8;
            double fr = 220 + 700 * Math.pow(u, 1.5);
            phase += 2 * Math.PI * fr / SR;
            double tone = Math.sin(phase) * (0.6 + 0.4 * Math.sin(2 * Math.PI * 18 * t)) * u * 0.35;
            b[i] = (float) (riser + tone);
        }
        Synth.fadeEdges(b, 0.05, 0.02);
        Synth.normalize(b, 0.6);
        return b;
    }

    /** Soft "thup" when fruit is tossed up. */
    private static float[] launch(Random rnd) {
        float[] b = Synth.sweepSine(0.2, 150, 60, 0.04, 0.05);
        Synth.Svf f = new Synth.Svf();
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) SR;
            f.process(rnd.nextDouble() * 2 - 1, 700, 0.8);
            b[i] += (float) (f.low * Math.exp(-t / 0.02) * 0.5);
        }
        Synth.normalize(b, 0.5);
        return b;
    }

    /** Losing a life: a dull thud and a descending, low-passed "bwomp". */
    private static float[] lifeLost() {
        float[] b = Synth.buffer(0.7);
        float[] thud = Synth.sweepSine(0.3, 120, 50, 0.06, 0.08);
        Synth.add(b, thud, 0, 0.8);
        Synth.Svf f = new Synth.Svf();
        double phase = 0;
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) SR;
            double fr = 330 * Math.exp(-t / 0.25) + 110;
            phase += fr / SR;
            double saw = 2 * (phase - Math.floor(phase + 0.5));
            f.process(saw, 1200 * Math.exp(-t / 0.2) + 200, 0.6);
            b[i] += (float) (f.low * (1 - Math.exp(-t / 0.01)) * Math.exp(-t / 0.22) * 0.6);
        }
        Synth.fadeEdges(b, 0.001, 0.1);
        Synth.normalize(b, 0.75);
        return b;
    }

    /** Deep temple gong for game over: detuned inharmonic partials with long decays. */
    private static float[] gong(Random rnd) {
        double[] ratios = {1, 1.005, 1.52, 2.0, 2.01, 2.41, 2.98, 3.6, 4.6, 5.9};
        double[] amps = {1, 0.6, 0.55, 0.5, 0.3, 0.35, 0.3, 0.2, 0.15, 0.08};
        double[] decays = {3.6, 3.4, 2.6, 2.2, 2.0, 1.6, 1.3, 1.0, 0.7, 0.5};
        float[] b = Synth.bell(4.2, 98, ratios, amps, decays, 0.012);
        Synth.Svf f = new Synth.Svf();
        for (int i = 0; i < (int) (0.08 * SR); i++) {
            double t = i / (double) SR;
            f.process(rnd.nextDouble() * 2 - 1, 900, 0.7);
            b[i] += (float) (f.low * Math.exp(-t / 0.02) * 0.8);
        }
        Synth.fadeEdges(b, 0.001, 0.5);
        Synth.normalize(b, 0.8);
        return b;
    }

    /** Taiko drum: a pitch-dropping membrane tone plus a slap of filtered noise. */
    private static float[] taiko(Random rnd) {
        float[] b = Synth.sweepSine(1.0, 150, 62, 0.03, 0.28);
        Synth.Svf f = new Synth.Svf();
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) SR;
            f.process(rnd.nextDouble() * 2 - 1, 1800, 0.7);
            b[i] += (float) (f.low * Math.exp(-t / 0.015) * 0.6 + Math.sin(2 * Math.PI * 168 * t) * Math.exp(-t / 0.12) * 0.22);
        }
        Synth.fadeEdges(b, 0.0005, 0.2);
        Synth.normalize(b, 0.9);
        return b;
    }

    /** Crystalline shimmer for the Frost power-up. */
    private static float[] frost(Random rnd) {
        float[] b = Synth.buffer(1.3);
        for (int k = 0; k < 16; k++) {
            double start = rnd.nextDouble() * 0.7;
            double f = 2200 + rnd.nextDouble() * 3200;
            float[] ping = Synth.bell(0.5, f, new double[]{1, 2.3}, new double[]{1, 0.3}, new double[]{0.14, 0.06}, 0.001);
            Synth.add(b, ping, start, 0.25 + rnd.nextDouble() * 0.2);
        }
        Synth.Svf f = new Synth.Svf();
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) SR;
            f.process(rnd.nextDouble() * 2 - 1, 6000 * Math.exp(-t / 0.4) + 300, 0.7);
            b[i] += (float) (f.low * Math.exp(-t / 0.35) * 0.35);
        }
        Synth.fadeEdges(b, 0.001, 0.2);
        Synth.normalize(b, 0.6);
        return b;
    }

    /** Two bright bell pings, like a coin, for the Golden Apple. */
    private static float[] coin() {
        float[] b = Synth.buffer(1.0);
        double[] r = {1, 2.0, 3.0, 4.2};
        double[] a = {1, 0.4, 0.25, 0.12};
        double[] d = {0.5, 0.3, 0.2, 0.12};
        Synth.add(b, Synth.bell(0.6, 1318.5, r, a, d, 0.001), 0, 0.7);
        Synth.add(b, Synth.bell(0.8, 1975.5, r, a, d, 0.001), 0.075, 0.8);
        Synth.normalize(b, 0.55);
        return b;
    }
}

package pulpronin.audio;

import java.util.Random;

/**
 * Digital signal processing building blocks used to synthesise every sound effect from scratch:
 * noise, a state-variable filter, oscillators with pitch sweeps, envelopes, Karplus-Strong plucked strings
 * and an inharmonic bell/gong model.
 */
final class Synth {
    static final int SR = AudioEngine.RATE;

    private Synth() {
    }

    static float[] buffer(double seconds) {
        return new float[(int) Math.ceil(seconds * SR)];
    }

    /**
     * Chamberlin state-variable filter: one input sample produces low-pass, band-pass and high-pass outputs.
     * The cutoff can change every sample, which is how the swooshes and splats get their sweeping character.
     */
    static final class Svf {
        double low, band, high;

        void process(double in, double cutoff, double q) {
            double f = 2 * Math.sin(Math.PI * Math.min(cutoff, SR * 0.16) / SR);
            low += f * band;
            high = in - low - q * band;
            band += f * high;
        }
    }

    static double expDecay(double t, double tau) {
        return Math.exp(-t / tau);
    }

    /** Scales the buffer so its loudest sample has the given magnitude. */
    static void normalize(float[] b, double peak) {
        double max = 1e-9;
        for (float v : b) max = Math.max(max, Math.abs(v));
        float k = (float) (peak / max);
        for (int i = 0; i < b.length; i++) b[i] *= k;
    }

    /** Short fades at both ends to avoid clicks. */
    static void fadeEdges(float[] b, double inSec, double outSec) {
        int ni = (int) (inSec * SR), no = (int) (outSec * SR);
        for (int i = 0; i < ni && i < b.length; i++) b[i] *= i / (float) ni;
        for (int i = 0; i < no && i < b.length; i++) b[b.length - 1 - i] *= i / (float) no;
    }

    static void add(float[] dst, float[] src, double offsetSec, double gain) {
        int off = (int) (offsetSec * SR);
        for (int i = 0; i < src.length && i + off < dst.length; i++) dst[i + off] += src[i] * gain;
    }

    /** Sine with an exponential pitch glide from f0 toward f1 (time constant tau), amplitude decay. */
    static float[] sweepSine(double seconds, double f0, double f1, double tau, double ampTau) {
        float[] b = buffer(seconds);
        double phase = 0;
        for (int i = 0; i < b.length; i++) {
            double t = i / (double) SR;
            double f = f1 + (f0 - f1) * Math.exp(-t / tau);
            phase += 2 * Math.PI * f / SR;
            b[i] = (float) (Math.sin(phase) * Math.exp(-t / ampTau) * Math.min(1, t / 0.002));
        }
        return b;
    }

    /**
     * Inharmonic bell: a sum of exponentially decaying sine partials. Chimes, coins and the game-over gong
     * all come from this with different partial ratios and decay times.
     */
    static float[] bell(double seconds, double base, double[] ratios, double[] amps, double[] decays, double attack) {
        float[] b = buffer(seconds);
        for (int p = 0; p < ratios.length; p++) {
            double w = 2 * Math.PI * base * ratios[p] / SR;
            for (int i = 0; i < b.length; i++) {
                double t = i / (double) SR;
                double env = Math.exp(-t / decays[p]) * Math.min(1, t / attack);
                b[i] += (float) (Math.sin(w * i) * amps[p] * env);
            }
        }
        return b;
    }

    /**
     * Karplus-Strong plucked string (used for the koto-like notes): a burst of filtered noise circulates
     * in a delay line one period long; averaging adjacent samples on each pass damps the high harmonics,
     * just like a real vibrating string.
     */
    static float[] pluck(double freq, double seconds, double decay, long seed) {
        Random rnd = new Random(seed);
        float[] b = buffer(seconds);
        int n = Math.max(2, (int) Math.round(SR / freq));
        double[] line = new double[n];
        double prev = 0;
        for (int i = 0; i < n; i++) {
            double v = rnd.nextDouble() * 2 - 1;
            prev = prev * 0.45 + v * 0.55;  // softer pluck
            line[i] = prev;
        }
        int idx = 0;
        for (int i = 0; i < b.length; i++) {
            double out = line[idx];
            int nx = idx + 1 == n ? 0 : idx + 1;
            line[idx] = decay * 0.5 * (line[idx] + line[nx]);
            idx = nx;
            b[i] = (float) out;
        }
        return b;
    }
}

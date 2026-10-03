package pulpronin.audio;

/**
 * Compact Freeverb-style reverb: parallel damped comb filters (the dense echoes of a room) followed by series
 * all-pass filters (which smear them into a smooth tail). Mono in, stereo out.
 */
final class Reverb {
    private final float[][] combL = {new float[1116], new float[1188], new float[1277], new float[1356]};
    private final float[][] combR = {new float[1139], new float[1211], new float[1300], new float[1379]};
    private final int[] ciL = new int[4], ciR = new int[4];
    private final float[] fsL = new float[4], fsR = new float[4];
    private final float[][] apL = {new float[556], new float[441]};
    private final float[][] apR = {new float[579], new float[464]};
    private final int[] aiL = new int[2], aiR = new int[2];
    private static final float FEEDBACK = 0.83f, DAMP = 0.32f, WET = 0.34f;

    /** Adds the reverberated signal of {@code in} to the {@code l} and {@code r} buffers. */
    void process(float[] in, float[] l, float[] r, int n) {
        for (int i = 0; i < n; i++) {
            float x = in[i] * 0.18f;
            float ol = 0, or = 0;
            for (int c = 0; c < 4; c++) {
                float[] b = combL[c];
                float y = b[ciL[c]];
                fsL[c] = y * (1 - DAMP) + fsL[c] * DAMP;
                b[ciL[c]] = x + fsL[c] * FEEDBACK;
                if (++ciL[c] >= b.length) ciL[c] = 0;
                ol += y;
                b = combR[c];
                y = b[ciR[c]];
                fsR[c] = y * (1 - DAMP) + fsR[c] * DAMP;
                b[ciR[c]] = x + fsR[c] * FEEDBACK;
                if (++ciR[c] >= b.length) ciR[c] = 0;
                or += y;
            }
            for (int a = 0; a < 2; a++) {
                float[] b = apL[a];
                float bo = b[aiL[a]];
                float o = -ol + bo;
                b[aiL[a]] = ol + bo * 0.5f;
                if (++aiL[a] >= b.length) aiL[a] = 0;
                ol = o;
                b = apR[a];
                bo = b[aiR[a]];
                o = -or + bo;
                b[aiR[a]] = or + bo * 0.5f;
                if (++aiR[a] >= b.length) aiR[a] = 0;
                or = o;
            }
            l[i] += ol * WET;
            r[i] += or * WET;
        }
    }

    /**
     * Renders a sound with its reverb tail baked in (mono). Used where sounds are played by a back end that has
     * no live reverb.
     */
    static float[] bake(float[] dry, double send, double tailSeconds) {
        int n = dry.length + (int) (tailSeconds * Synth.SR);
        float[] in = new float[n], l = new float[n], r = new float[n];
        for (int i = 0; i < dry.length; i++) in[i] = (float) (dry[i] * send);
        new Reverb().process(in, l, r, n);
        float[] out = new float[n];
        int fade = (int) (0.25 * Synth.SR);
        for (int i = 0; i < n; i++) {
            float wet = (l[i] + r[i]) * 0.5f;
            float v = (i < dry.length ? dry[i] : 0) + wet;
            if (i > n - fade) v *= (n - i) / (float) fade;
            out[i] = v;
        }
        return out;
    }
}

package pulpronin.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * A tiny real-time software mixer built on {@code javax.sound.sampled}.
 *
 * <p>A dedicated thread repeatedly mixes all active voices into a short block of 16-bit stereo PCM and writes
 * it to the sound card. Each voice is a mono sample buffer played at an arbitrary rate (for pitch variation,
 * using linear interpolation), with its own gain, stereo pan and reverb send. A small Schroeder/Freeverb style
 * reverb gives everything a sense of space, and a soft clipper keeps loud moments (explosions!) from
 * distorting. If no audio device is available the engine silently disables itself.
 */
public final class AudioEngine implements AudioOutput {
    public static final int RATE = 44100;
    private static final int BLOCK = 512;

    /** A playing sound. Gain can be changed while it plays (used for the looping fuse hiss). */
    public static final class Voice implements AudioOutput.Loop {
        final float[] data;
        final double step;
        final float panL, panR, send;
        final boolean loop;
        double pos;
        int delay;
        float current;
        volatile float gain;
        volatile boolean stopped;

        Voice(float[] data, double gain, double pan, double rate, double send, int delay, boolean loop) {
            this.data = data;
            this.step = rate;
            double p = (Math.max(-1, Math.min(1, pan)) + 1) * Math.PI / 4;
            this.panL = (float) Math.cos(p);
            this.panR = (float) Math.sin(p);
            this.send = (float) send;
            this.loop = loop;
            this.delay = delay;
            this.gain = (float) gain;
            this.current = loop ? 0 : (float) gain;
        }

        @Override
        public void setGain(double g) {
            gain = (float) g;
        }

        @Override
        public void stop() {
            stopped = true;
        }
    }

    private final ConcurrentLinkedQueue<Voice> incoming = new ConcurrentLinkedQueue<>();
    private final ArrayList<Voice> active = new ArrayList<>();
    private final Reverb reverb = new Reverb();
    private SourceDataLine line;
    private Thread thread;
    private volatile boolean running;
    private volatile float master = 0.85f;
    private volatile boolean muted;
    private float masterNow;

    /** Opens the audio device and starts the mixing thread. Returns false if audio is unavailable. */
    @Override
    public boolean start() {
        try {
            AudioFormat fmt = new AudioFormat(RATE, 16, 2, true, false);
            line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt, BLOCK * 4 * 4);
            line.start();
        } catch (Exception | LinkageError e) {
            line = null;
            return false;
        }
        running = true;
        thread = new Thread(this::run, "pulp-ronin-audio");
        thread.setDaemon(true);
        thread.setPriority(Thread.MAX_PRIORITY);
        thread.start();
        return true;
    }

    @Override
    public boolean isAvailable() {
        return line != null;
    }

    @Override
    public void shutdown() {
        running = false;
        if (line != null) {
            try {
                line.stop();
                line.close();
            } catch (Exception ignored) {
                // closing a dead device is harmless
            }
        }
    }

    @Override
    public void setMuted(boolean m) {
        muted = m;
    }

    @Override
    public boolean isMuted() {
        return muted;
    }

    /**
     * Queues a sound.
     *
     * @param rate   playback speed (1 = original pitch)
     * @param pan    -1 (left) .. 1 (right)
     * @param send   amount sent to the reverb (0..1)
     * @param delay  start delay in seconds
     */
    public Voice play(float[] data, double gain, double pan, double rate, double send, double delay, boolean loop) {
        Voice v = new Voice(data, gain, pan, rate, send, (int) (delay * RATE), loop);
        if (line != null) incoming.add(v);
        return v;
    }

    @Override
    public void play(float[] data, double gain, double pan, double rate, double send, double delay) {
        play(data, gain, pan, rate, send, delay, false);
    }

    @Override
    public Loop loop(float[] data, double gain) {
        return play(data, gain, 0, 1, 0.05, 0, true);
    }

    private void run() {
        float[] l = new float[BLOCK], r = new float[BLOCK], rev = new float[BLOCK];
        byte[] out = new byte[BLOCK * 4];
        while (running) {
            Voice nv;
            while ((nv = incoming.poll()) != null) active.add(nv);
            java.util.Arrays.fill(l, 0);
            java.util.Arrays.fill(r, 0);
            java.util.Arrays.fill(rev, 0);

            for (int vi = active.size() - 1; vi >= 0; vi--) {
                Voice v = active.get(vi);
                if (mix(v, l, r, rev)) {
                    active.set(vi, active.get(active.size() - 1));
                    active.remove(active.size() - 1);
                }
            }
            reverb.process(rev, l, r, BLOCK);

            float target = muted ? 0 : master;
            for (int i = 0; i < BLOCK; i++) {
                masterNow += (target - masterNow) * 0.002f;
                int li = toPcm(l[i] * masterNow), ri = toPcm(r[i] * masterNow);
                out[i * 4] = (byte) li;
                out[i * 4 + 1] = (byte) (li >> 8);
                out[i * 4 + 2] = (byte) ri;
                out[i * 4 + 3] = (byte) (ri >> 8);
            }
            line.write(out, 0, out.length);
        }
    }

    /** Mixes one block of a voice. Returns true when the voice has finished. */
    private static boolean mix(Voice v, float[] l, float[] r, float[] rev) {
        float[] d = v.data;
        int len = d.length;
        for (int i = 0; i < BLOCK; i++) {
            if (v.delay > 0) {
                v.delay--;
                continue;
            }
            float target = v.stopped ? 0 : v.gain;
            v.current += (target - v.current) * 0.004f;
            if (v.stopped && v.current < 0.0005f) return true;
            int ip = (int) v.pos;
            if (ip >= len - 1) {
                if (!v.loop) return true;
                v.pos -= (len - 1);
                ip = (int) v.pos;
            }
            float frac = (float) (v.pos - ip);
            float s = (d[ip] + (d[ip + 1] - d[ip]) * frac) * v.current;
            l[i] += s * v.panL;
            r[i] += s * v.panR;
            rev[i] += s * v.send;
            v.pos += v.step;
        }
        return false;
    }

    /** Soft clipper (rational tanh approximation) and conversion to 16-bit. */
    private static int toPcm(float x) {
        if (x > 3) x = 3;
        if (x < -3) x = -3;
        float y = x * (27 + x * x) / (27 + 9 * x * x);
        return (int) (y * 32000);
    }
}

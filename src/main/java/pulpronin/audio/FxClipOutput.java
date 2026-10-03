package pulpronin.audio;

import javafx.scene.media.AudioClip;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Plays the synthesised sounds through JavaFX {@link AudioClip}s. Used on macOS, where it avoids the microphone
 * permission prompt that {@code javax.sound} triggers (see {@link AudioOutput}).
 *
 * <p>During loading every sound is written once to a small temporary WAV file with its reverb baked in, and
 * loaded as a clip. Clips support volume, stereo position and playback rate per play, and the platform mixes
 * overlapping clips, which covers everything the game needs. Delayed notes (arpeggios) are scheduled on a timer.
 */
final class FxClipOutput implements AudioOutput {
    private static final double MASTER = 0.8;

    private final Map<float[], AudioClip> clips = new IdentityHashMap<>();
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "pulp-ronin-sound-timer");
        t.setDaemon(true);
        return t;
    });
    private Path dir;
    private int counter;
    private volatile boolean available;
    private volatile boolean muted;

    @Override
    public synchronized void prepare(float[] sample, double reverbSend) {
        if (clips.containsKey(sample)) return;
        try {
            if (dir == null) {
                dir = Files.createTempDirectory("pulp-ronin-sounds");
                dir.toFile().deleteOnExit();
            }
            Path file = dir.resolve("sound-" + (counter++) + ".wav");
            float[] baked = reverbSend > 0.01 ? Reverb.bake(sample, reverbSend, 1.2) : sample;
            writeWav(file, baked);
            file.toFile().deleteOnExit();
            clips.put(sample, new AudioClip(file.toUri().toString()));
        } catch (IOException | RuntimeException e) {
            // A missing sound is not worth crashing over; the game simply plays without it.
        }
    }

    @Override
    public boolean start() {
        available = !clips.isEmpty();
        return available;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public void play(float[] sample, double gain, double pan, double rate, double reverbSend, double delaySeconds) {
        AudioClip clip = clips.get(sample);
        if (clip == null || muted) return;
        double volume = Math.max(0, Math.min(1, gain * MASTER));
        double r = Math.max(0.125, Math.min(8, rate));
        double p = Math.max(-1, Math.min(1, pan));
        Runnable go = () -> {
            if (!muted) clip.play(volume, 0, r, p, 1);
        };
        if (delaySeconds > 0.001) timer.schedule(go, Math.round(delaySeconds * 1000), TimeUnit.MILLISECONDS);
        else go.run();
    }

    @Override
    public Loop loop(float[] sample, double gain) {
        AudioClip clip = clips.get(sample);
        if (clip == null || muted) return NO_LOOP;
        clip.setCycleCount(AudioClip.INDEFINITE);
        clip.play(Math.max(0, Math.min(1, gain * MASTER)));
        return new Loop() {
            @Override
            public void setGain(double g) {
                // Clips cannot change volume while playing; the fuse keeps its starting level.
            }

            @Override
            public void stop() {
                clip.stop();
            }
        };
    }

    @Override
    public void setMuted(boolean m) {
        muted = m;
        if (m) clips.values().forEach(AudioClip::stop);
    }

    @Override
    public boolean isMuted() {
        return muted;
    }

    @Override
    public void shutdown() {
        available = false;
        timer.shutdownNow();
        clips.values().forEach(AudioClip::stop);
    }

    private static final Loop NO_LOOP = new Loop() {
        @Override
        public void setGain(double gain) {
        }

        @Override
        public void stop() {
        }
    };

    /** Writes 16-bit mono PCM in a standard RIFF/WAVE container. */
    private static void writeWav(Path file, float[] samples) throws IOException {
        int dataBytes = samples.length * 2;
        ByteBuffer b = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + dataBytes);
        b.put("WAVE".getBytes(StandardCharsets.US_ASCII));
        b.put("fmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16);
        b.putShort((short) 1).putShort((short) 1).putInt(Synth.SR).putInt(Synth.SR * 2);
        b.putShort((short) 2).putShort((short) 16);
        b.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(dataBytes);
        for (float v : samples) {
            float c = Math.max(-1f, Math.min(1f, v));
            b.putShort((short) Math.round(c * 32000));
        }
        Files.write(file, b.array());
    }
}

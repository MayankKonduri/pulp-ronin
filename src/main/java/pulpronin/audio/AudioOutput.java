package pulpronin.audio;

/**
 * Where the synthesised sounds get played. Two implementations exist:
 * <ul>
 *   <li>{@link AudioEngine} – a real-time software mixer on {@code javax.sound} (Windows, Linux).</li>
 *   <li>{@link FxClipOutput} – JavaFX {@code AudioClip}s (macOS). On a Mac, {@code javax.sound} scans every audio
 *       device, microphones included, which makes macOS ask for microphone permission and stalls the game until
 *       the player answers. JavaFX's player only ever uses the speakers.</li>
 * </ul>
 */
interface AudioOutput {
    /** A sound that repeats until stopped. */
    interface Loop {
        void setGain(double gain);

        void stop();
    }

    /** Opens the audio device. Returns false if sound is unavailable (the game then runs silently). */
    boolean start();

    boolean isAvailable();

    /** Called once per sound during loading, off the UI thread, so a back end can pre-load it. */
    default void prepare(float[] sample, double reverbSend) {
    }

    /**
     * @param pan        -1 (left) .. 1 (right)
     * @param rate       playback speed (1 = original pitch)
     * @param reverbSend how much of the sound feeds the reverb (0..1)
     */
    void play(float[] sample, double gain, double pan, double rate, double reverbSend, double delaySeconds);

    Loop loop(float[] sample, double gain);

    void setMuted(boolean muted);

    boolean isMuted();

    void shutdown();
}

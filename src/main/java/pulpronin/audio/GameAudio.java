package pulpronin.audio;

import pulpronin.entity.PowerUp;
import pulpronin.gfx.View;
import pulpronin.util.Rng;

/**
 * Game-facing sound API. Gameplay code asks for meaningful events ("a fruit was sliced at x") and this class
 * picks the right synthesised sample, randomises pitch slightly so repeats never sound robotic, pans the
 * sound to where it happened on screen, and decides how much reverb it gets.
 */
public final class GameAudio {
    /** macOS uses JavaFX clips (no microphone prompt); -Dpulpronin.audio=fx forces that path elsewhere for testing. */
    private static final boolean USE_CLIPS = System.getProperty("os.name", "").toLowerCase().contains("mac")
            || "fx".equals(System.getProperty("pulpronin.audio"));

    private final AudioOutput engine = USE_CLIPS ? new FxClipOutput() : new AudioEngine();
    private SoundBank bank;
    private AudioOutput.Loop fuseVoice;
    private double swooshCooldown;
    private double ambientTimer = 1.5;
    private int lastNote = 4;

    /** Synthesises all sounds and hands them to the audio back end (call off the UI thread; it takes a moment). */
    public void prepare() {
        bank = new SoundBank();
        // Each sound with the reverb amount it is played with (back ends without live reverb bake it in).
        for (float[] s : bank.swooshes) engine.prepare(s, 0.12);
        for (float[] s : bank.slices) engine.prepare(s, 0.1);
        for (float[] s : bank.koto) engine.prepare(s, 0.55);
        engine.prepare(bank.fuse, 0);
        engine.prepare(bank.bombToss, 0.1);
        engine.prepare(bank.explosion, 0.45);
        engine.prepare(bank.tension, 0.3);
        engine.prepare(bank.launch, 0.05);
        engine.prepare(bank.chime, 0.45);
        engine.prepare(bank.lifeLost, 0.2);
        engine.prepare(bank.gong, 0.55);
        engine.prepare(bank.taiko, 0.35);
        engine.prepare(bank.frost, 0.6);
        engine.prepare(bank.coin, 0.5);
        engine.prepare(bank.tick, 0);
    }

    public void start() {
        engine.start();
    }

    public void shutdown() {
        engine.shutdown();
    }

    public boolean isMuted() {
        return engine.isMuted();
    }

    public void setMuted(boolean muted) {
        engine.setMuted(muted);
    }

    /** Short description of the active sound back end, for diagnostics. */
    public String describe() {
        return engine.getClass().getSimpleName() + (engine.isAvailable() ? " (sound on)" : " (no sound device)");
    }

    private boolean ready() {
        return bank != null && engine.isAvailable();
    }

    private static double pan(double x) {
        return Math.max(-1, Math.min(1, (x / View.W * 2 - 1) * 0.75));
    }

    private void play(float[] s, double gain, double pan, double rate, double send, double delay) {
        if (ready()) engine.play(s, gain, pan, rate, send, delay);
    }

    public void update(double realDt) {
        swooshCooldown -= realDt;
    }

    /** Blade swing; throttled so a long swipe produces one whoosh, not dozens. */
    public void swoosh(double x, double speed) {
        if (swooshCooldown > 0 || !ready()) return;
        swooshCooldown = 0.17;
        double g = Math.min(0.75, 0.25 + speed / 5000);
        play(Rng.pick(bank.swooshes), g, pan(x), Rng.range(0.9, 1.15), 0.12, 0);
    }

    public void slice(double x, double size) {
        if (!ready()) return;
        double rate = Rng.range(0.92, 1.1) * (size > 55 ? 0.85 : 1.0);
        play(Rng.pick(bank.slices), 0.75, pan(x), rate, 0.1, 0);
    }

    public void launch(double x) {
        if (ready()) play(bank.launch, 0.35, pan(x), Rng.range(0.9, 1.2), 0.05, 0);
    }

    public void bombToss(double x) {
        if (ready()) play(bank.bombToss, 0.5, pan(x), Rng.range(0.95, 1.05), 0.1, 0);
    }

    /** Keeps the looping fuse hiss running while any bomb is on screen. */
    public void fuse(boolean active, double loudness) {
        if (!ready()) return;
        if (active) {
            double gain = 0.32 * Math.min(1.5, loudness);
            if (fuseVoice == null) fuseVoice = engine.loop(bank.fuse, gain);
            fuseVoice.setGain(gain);
        } else if (fuseVoice != null) {
            fuseVoice.stop();
            fuseVoice = null;
        }
    }

    public void tension() {
        if (ready()) play(bank.tension, 0.8, 0, 1, 0.3, 0);
    }

    public void explosion(double x) {
        if (ready()) play(bank.explosion, 1.0, pan(x) * 0.5, 1, 0.45, 0);
    }

    /** Rising chimes, one per fruit in the combo, climbing the pentatonic scale. */
    public void combo(int count) {
        if (!ready()) return;
        int[] steps = {0, 2, 4, 7, 9, 12, 14, 16, 19, 21};
        int n = Math.min(count, 8);
        for (int i = 0; i < n; i++) {
            double rate = Math.pow(2, steps[Math.min(steps.length - 1, i + Math.max(0, count - 3))] / 12.0);
            play(bank.chime, 0.42, (i % 2 == 0 ? -0.25 : 0.25), rate, 0.45, i * 0.065);
        }
    }

    public void lifeLost() {
        if (ready()) play(bank.lifeLost, 0.8, 0, 1, 0.2, 0);
    }

    public void gameOver() {
        if (ready()) play(bank.gong, 0.9, 0, 1, 0.55, 0);
    }

    public void taiko(double gain) {
        if (ready()) play(bank.taiko, gain, 0, Rng.range(0.97, 1.03), 0.35, 0);
    }

    /** Short koto strum used when a menu option is chosen. */
    public void menuSelect() {
        if (!ready()) return;
        int[] notes = {2, 4, 5, 7};
        for (int i = 0; i < notes.length; i++) play(bank.koto[notes[i]], 0.5, -0.3 + i * 0.2, 1, 0.5, i * 0.045);
        taiko(0.6);
    }

    public void powerUp(PowerUp p) {
        if (!ready()) return;
        switch (p) {
            case FROST:
                play(bank.frost, 0.85, 0, 1, 0.6, 0);
                break;
            case GOLD:
                play(bank.coin, 0.8, 0, 1, 0.5, 0);
                play(bank.coin, 0.5, 0.3, 1.5, 0.5, 0.18);
                break;
            default: {
                double[] hits = {0, 0.11, 0.2, 0.27, 0.33, 0.38};
                for (int i = 0; i < hits.length; i++) play(bank.taiko, 0.35 + i * 0.1, 0, 1.0 + i * 0.03, 0.3, hits[i]);
                play(bank.swooshes[3], 0.6, 0, 0.7, 0.3, 0.2);
                break;
            }
        }
    }

    public void tick() {
        if (ready()) play(bank.tick, 0.35, 0, Rng.range(0.95, 1.05), 0, 0);
    }

    /** Ascending koto arpeggio for a new high score. */
    public void fanfare() {
        if (!ready()) return;
        int[] notes = {0, 2, 3, 5, 7, 9};
        for (int i = 0; i < notes.length; i++) play(bank.koto[notes[i]], 0.55, -0.4 + i * 0.16, 1, 0.55, i * 0.11);
        play(bank.chime, 0.4, 0, 1, 0.6, notes.length * 0.11);
    }

    /** Gentle generative koto music on the title screen: random walks over the pentatonic scale. */
    public void ambient(double realDt) {
        if (!ready()) return;
        ambientTimer -= realDt;
        if (ambientTimer > 0) return;
        ambientTimer = Rng.range(0.45, 1.3);
        if (Rng.chance(0.15)) ambientTimer += 1.2;
        lastNote = Math.max(0, Math.min(bank.koto.length - 1, lastNote + Rng.range(-2, 2)));
        play(bank.koto[lastNote], Rng.range(0.16, 0.3), Rng.range(-0.6, 0.6), 1, 0.6, 0);
        if (Rng.chance(0.2)) {
            int harmony = Math.max(0, lastNote - 2);
            play(bank.koto[harmony], Rng.range(0.1, 0.18), Rng.range(-0.6, 0.6), 1, 0.6, 0.02);
        }
    }
}

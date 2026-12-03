package sugilanon.intro;

import sugilanon.core.GameSettings;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * THE SOUND OF THE INTRODUCTION. The project has no music files, so everything is made in code:
 * one background-music "mood" (pad chord + kulintang-style plucks + heartbeat) and ambience layers (wind, birds, crickets, rumble)
 * that glide smoothly from one mood to the next, plus one-shot sound effects (boom, portal, scream, chime ...).
 *
 * A single daemon thread fills the sound card's buffer, so the game thread never blocks. If there is no audio device the object
 * simply stays silent. The music never restarts between dialogue lines: only the target mood changes and the numbers glide to it.
 */
public final class IntroAudio {
    /** The music/ambience "colour" of a panel. Order of the numbers: see PARAMS. */
    public enum Mood {
        //            chord (Hz)                    pad  mel  rate minor pulse bpm  wind bird cricket rumble
        SILENT   (  0,   0,   0,                   0,   0,   0.0, 0,   0,    60,  0,   0,   0,      0),
        PEACEFUL (146.8, 220.0, 370.0,             0.5, 0.45, 0.9, 0,  0,    60,  0.25, 0.9, 0,     0),
        MYSTERY  (146.8, 220.0, 349.2,             0.5, 0.40, 0.7, 1,  0,    60,  0.35, 0,   0.6,   0.15),
        SUSPENSE ( 73.4, 110.0, 155.6,             0.6, 0.25, 0.5, 1,  0.7,  72,  0.40, 0,   0.2,   0.5),
        PEAK     ( 73.4, 116.5, 164.8,             0.8, 0.60, 3.2, 1,  0.9, 120,  0.60, 0,   0,     0.8),
        EERIE    ( 98.0, 138.6, 207.7,             0.5, 0.25, 0.4, 1,  0.2,  50,  0.70, 0,   0,     0.35),
        ADVENTURE(146.8, 220.0, 329.6,             0.5, 0.55, 1.8, 0,  0.3,  90,  0.20, 0.2, 0,     0),
        EPIC     ( 73.4, 146.8, 233.1,             0.8, 0.50, 1.4, 1,  0.6,  66,  0.30, 0,   0,     0.3);

        private final double[] v;
        Mood(double... v) { this.v = v; }
    }

    /** One-shot sound effects. */
    public enum Sfx {
        POP(0.3), BOOM(2.4), WHOOSH(2.0), CREAK_WHOOSH(2.4), WHISPER(2.4), CRACK(1.6), PORTAL(2.8), SCREECH(1.7),
        CHIME(2.6), LAUGH(1.5), HMPH(0.6), DEEP(3.2), IMPACT(4.0);
        final double seconds;
        Sfx(double s) { seconds = s; }
    }

    private static final float RATE = 22050f;
    private static final int CHUNK = 512, MAX_VOICES = 7;
    // indices into the parameter arrays
    private static final int F1 = 0, F2 = 1, F3 = 2, PAD = 3, MEL = 4, RATE_I = 5, MINOR = 6, PULSE = 7, BPM = 8, WIND = 9, BIRD = 10, CRICKET = 11, RUMBLE = 12, N = 13;

    private static final class Voice {
        final Sfx type; int age; double lp, lp2, extra; final double seed;
        Voice(Sfx t, double seed) { type = t; this.seed = seed; }
    }

    private final double[] cur = new double[N], tgt = new double[N];
    private final Queue<Sfx> pending = new ConcurrentLinkedQueue<>();      // effects asked for by the game thread
    private final List<Voice> voices = new ArrayList<>();
    private volatile double masterTarget = 1, fadeSeconds = 1.5;
    private volatile boolean running = true, closeWhenSilent;
    private double master = 0;
    private SourceDataLine line;
    private Thread thread;

    // synthesiser state (touched only by the audio thread / the offline renderer)
    private final double[] padPhase = new double[3];
    private long seed = 0x9E3779B97F4A7C15L, sample;
    private final double[] mf = new double[10], mamp = new double[10], mdec = new double[10];
    private final int[] mage = new int[10];
    private double nextNote = 0, beatClock = 0, windLp1, windLp2, rumbleLp, lfo;
    private final double[] birdT = new double[3], birdF = new double[3];
    private int minorDegree;

    /** @param openDevice false = no sound card (used by the test which renders to memory). */
    public IntroAudio(boolean openDevice) {
        setMood(Mood.SILENT);
        System.arraycopy(tgt, 0, cur, 0, N);
        if (!openDevice) return;
        try {
            AudioFormat fmt = new AudioFormat(RATE, 16, 1, true, false);
            line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt, CHUNK * 2 * 5);
            line.start();
            thread = new Thread(this::run, "intro-audio");
            thread.setDaemon(true);
            thread.start();
        } catch (Throwable t) {                                             // no device, busy device ... stay silent
            line = null;
            thread = null;
        }
    }

    // ------------------------------------------------------------------ control (game thread)
    public void setMood(Mood m) {
        for (int i = 0; i < N; i++) tgt[i] = m.v[i];
        if (cur[F1] < 1) for (int i = F1; i <= F3; i++) cur[i] = tgt[i];        // first mood: no pitch glide up from 0 Hz
    }
    public void play(Sfx s) { if (s != null) pending.add(s); }
    /** Fades everything out, then releases the sound card. */
    public void fadeOutAndClose(double seconds) { fadeSeconds = Math.max(0.1, seconds); masterTarget = 0; closeWhenSilent = true; }
    /** Stops at once and releases the sound card. */
    public void close() { running = false; }
    public boolean isOpen() { return thread != null && thread.isAlive(); }

    // ------------------------------------------------------------------ audio thread
    private void run() {
        short[] buf = new short[CHUNK];
        byte[] bytes = new byte[CHUNK * 2];
        try {
            while (running) {
                render(buf, CHUNK);
                for (int i = 0; i < CHUNK; i++) { bytes[2 * i] = (byte) buf[i]; bytes[2 * i + 1] = (byte) (buf[i] >> 8); }
                line.write(bytes, 0, bytes.length);
                if (closeWhenSilent && master < 0.002 && masterTarget == 0) break;
            }
        } catch (Throwable ignored) {
            // sound must never crash the game
        } finally {
            try { line.stop(); line.flush(); line.close(); } catch (Throwable ignored) { }
        }
    }

    /** Renders n samples into out (used by the audio thread, and by tests without a sound card). */
    public void render(short[] out, int n) {
        double dt = n / (double) RATE;
        double k = 1 - Math.exp(-dt / 1.6);                                // moods glide over a few seconds
        for (int i = 0; i < N; i++) cur[i] += (tgt[i] - cur[i]) * k;
        for (Sfx s; (s = pending.poll()) != null; ) {
            if (voices.size() >= MAX_VOICES) voices.remove(0);
            voices.add(new Voice(s, rnd() * 100));
        }
        double want = GameSettings.isSoundOn() ? masterTarget : 0;
        double mk = 1 - Math.exp(-dt / (want < master ? fadeSeconds / 3 : 0.8));
        master += (want - master) * mk;

        for (int s = 0; s < n; s++) {
            sample++;
            double t = sample / (double) RATE;
            double v = 0;

            // --- pad: three soft sines with a slow shimmer
            double shimmer = 0.75 + 0.25 * Math.sin(2 * Math.PI * 0.11 * t);
            for (int j = 0; j < 3; j++) {
                padPhase[j] += cur[F1 + j] / RATE;
                padPhase[j] -= Math.floor(padPhase[j]);
                double a = 2 * Math.PI * padPhase[j];
                v += (Math.sin(a) + 0.32 * Math.sin(2 * a) + 0.12 * Math.sin(3 * a)) * 0.075 * cur[PAD] * shimmer;
            }

            // --- kulintang-style plucks
            if (cur[RATE_I] > 0.05 && cur[MEL] > 0.01) {
                nextNote -= 1.0 / RATE;
                if (nextNote <= 0) { nextNote += (0.6 + 0.8 * Math.abs(rnd())) / cur[RATE_I]; pluck(); }
            }
            for (int j = 0; j < mf.length; j++) {
                if (mamp[j] <= 0) continue;
                double age = mage[j]++ / (double) RATE;
                double env = Math.min(1, age * 220) * Math.exp(-age * mdec[j]);
                if (env < 0.001 && age > 0.05) { mamp[j] = 0; continue; }
                double w = 2 * Math.PI * mf[j] * age;
                v += mamp[j] * env * (Math.sin(w) + 0.5 * Math.sin(2.01 * w) * Math.exp(-age * 5) + 0.22 * Math.sin(3.17 * w) * Math.exp(-age * 9));
            }

            // --- heartbeat
            if (cur[PULSE] > 0.02) {
                beatClock += cur[BPM] / 60.0 / RATE;
                double ph = beatClock % 1.0;
                double lub = ph < 0.16 ? Math.exp(-ph * 26) : 0, dub = (ph > 0.26 && ph < 0.46) ? Math.exp(-(ph - 0.26) * 30) * 0.7 : 0;
                v += (lub + dub) * Math.sin(2 * Math.PI * 52 * ph * 1.0 + ph * 40) * 0.22 * cur[PULSE];
            }

            // --- wind (noise through two filters whose cut-off drifts)
            double nz = rnd();
            if (cur[WIND] > 0.01) {
                double c = 0.04 + 0.05 * (0.5 + 0.5 * Math.sin(2 * Math.PI * 0.13 * t)) + 0.02 * Math.sin(2 * Math.PI * 0.37 * t);
                windLp1 += (nz - windLp1) * c;
                windLp2 += (windLp1 - windLp2) * c * 0.8;
                v += (windLp1 - windLp2 * 0.6) * (0.9 + 0.6 * Math.sin(2 * Math.PI * 0.09 * t)) * 0.6 * cur[WIND];
            }
            // --- rumble
            if (cur[RUMBLE] > 0.01) {
                rumbleLp += (nz - rumbleLp) * 0.004;
                v += (rumbleLp * 5.5 + Math.sin(2 * Math.PI * 38 * t) * 0.14 * (0.6 + 0.4 * Math.sin(2 * Math.PI * 0.2 * t))) * 0.22 * cur[RUMBLE];
            }
            // --- birds
            if (cur[BIRD] > 0.01) {
                for (int b = 0; b < birdT.length; b++) {
                    if (birdT[b] <= 0) { if (Math.abs(rnd()) < 0.00007 * cur[BIRD]) { birdT[b] = 0.09 + 0.07 * Math.abs(rnd()); birdF[b] = 2300 + 1500 * Math.abs(rnd()); } continue; }
                    birdT[b] -= 1.0 / RATE;
                    double age = 1 - birdT[b] / 0.16;
                    double f = birdF[b] * (1 + 0.35 * age) + 160 * Math.sin(age * 70);
                    v += Math.sin(2 * Math.PI * f * t) * Math.sin(Math.PI * Math.max(0, Math.min(1, age))) * 0.05 * cur[BIRD];
                }
            }
            // --- crickets
            if (cur[CRICKET] > 0.01) {
                double burst = Math.max(0, Math.sin(2 * Math.PI * 2.6 * t));
                double gate = (Math.sin(2 * Math.PI * 31 * t) > 0.2 ? 1 : 0) * burst;
                double gate2 = (Math.sin(2 * Math.PI * 27 * t + 1) > 0.2 ? 1 : 0) * Math.max(0, Math.sin(2 * Math.PI * 2.1 * t + 2));
                v += (Math.sin(2 * Math.PI * 4300 * t) * gate + Math.sin(2 * Math.PI * 4700 * t) * gate2) * 0.022 * cur[CRICKET];
            }

            // --- sound effects
            for (int j = 0; j < voices.size(); j++) v += sfx(voices.get(j), nz);

            double o = Math.tanh(v * master * 1.1) * 0.8;
            out[s] = (short) Math.round(o * 30000);
        }
        voices.removeIf(vo -> vo.age / (double) RATE > vo.type.seconds);
    }

    private double rnd() {                                                 // xorshift noise in [-1, 1]
        seed ^= seed << 13; seed ^= seed >>> 7; seed ^= seed << 17;
        return ((seed >>> 11) / (double) (1L << 53)) * 2 - 1;
    }

    private void pluck() {
        int slot = 0;
        while (slot < mf.length - 1 && mamp[slot] > 0) slot++;
        int[] major = { 0, 2, 4, 7, 9 }, minor = { 0, 3, 5, 7, 10 };
        int[] sc = cur[MINOR] > 0.5 ? minor : major;
        minorDegree = Math.floorMod(minorDegree + (int) Math.signum(rnd()) * (1 + (int) (Math.abs(rnd()) * 2)), sc.length * 2);
        int semi = sc[minorDegree % sc.length] + 12 * (minorDegree / sc.length);
        mf[slot] = cur[F1] * 2 * Math.pow(2, semi / 12.0);
        mamp[slot] = 0.075 * cur[MEL] * (0.7 + 0.3 * Math.abs(rnd()));
        mdec[slot] = 2.6 + 1.4 * Math.abs(rnd());
        mage[slot] = 0;
    }

    /** One sample of one effect. */
    private double sfx(Voice vo, double nz) {
        double t = vo.age++ / (double) RATE, d = vo.type.seconds;
        if (t >= d) return 0;
        double TAU = 2 * Math.PI;
        switch (vo.type) {
            case POP: {
                double f = t < 0.12 ? 300 + 900 * (t / 0.12) : 1200;
                return Math.sin(TAU * f * t) * Math.exp(-t * 14) * 0.35;
            }
            case CHIME: {
                double o = 0;
                double[] fr = { 1318.5, 1760, 2093 };
                for (int i = 0; i < 3; i++) { double a = t - i * 0.12; if (a > 0) o += Math.sin(TAU * fr[i] * a) * Math.exp(-a * 2.2) * 0.14; }
                return o;
            }
            case HMPH: {
                double f = 420 - 130 * Math.min(1, t / 0.4);
                return Math.sin(TAU * f * t + 3 * Math.sin(TAU * 9 * t)) * Math.exp(-t * 6) * 0.25;
            }
            case DEEP: {
                double env = Math.sin(Math.PI * t / d);
                return (Math.sin(TAU * 55 * t) + 0.6 * Math.sin(TAU * 82.4 * t)) * env * env * 0.35;
            }
            case BOOM: case IMPACT: {
                double f = 110 * Math.exp(-t * 1.4) + 28;
                vo.extra += f / RATE;
                vo.lp += (nz - vo.lp) * 0.08;
                double o = Math.sin(TAU * vo.extra) * Math.exp(-t * 1.5) * 1.0 + vo.lp * Math.exp(-t * 5) * 1.6;
                if (vo.type == Sfx.IMPACT) {
                    double[] r = { 1, 2.76, 5.4 };
                    for (int i = 0; i < 3; i++) o += Math.sin(TAU * 98 * r[i] * t) * Math.exp(-t * (0.9 + i * 0.7)) * 0.22;
                    o += Math.sin(TAU * 220 * t) * Math.exp(-t * 0.8) * 0.12;
                }
                return o * 0.7;
            }
            case WHOOSH: case CREAK_WHOOSH: {
                double o = 0;
                double wt = vo.type == Sfx.CREAK_WHOOSH ? t - 0.9 : t;
                if (vo.type == Sfx.CREAK_WHOOSH && t < 0.9) {               // KRRR: a wooden creak (noise gated at ~38 Hz, slowing down)
                    double gate = Math.sin(TAU * (46 - 14 * t) * t) > 0 ? 1 : 0.15;
                    vo.lp += (nz - vo.lp) * 0.18;
                    return vo.lp * gate * Math.sin(Math.PI * t / 0.9) * 0.9;
                }
                double dd = d - (vo.type == Sfx.CREAK_WHOOSH ? 0.9 : 0);
                double c = 0.05 + 0.5 * (wt / dd);
                vo.lp += (nz - vo.lp) * c;
                vo.lp2 += (vo.lp - vo.lp2) * c;
                o = (vo.lp - vo.lp2) * 3.2 * Math.pow(Math.sin(Math.PI * wt / dd), 2);
                return o * 0.7;
            }
            case WHISPER: {
                vo.lp += (nz - vo.lp) * 0.55;
                double hiss = nz - vo.lp;                                   // high-pass noise = "sss"
                double syl = Math.pow(Math.abs(Math.sin(TAU * 1.7 * t + vo.seed)), 1.5);
                return hiss * syl * Math.sin(Math.PI * t / d) * 0.55;
            }
            case CRACK: {
                if (t < 1.1 && Math.abs(rnd()) < 0.0007) vo.extra = 1;
                vo.extra *= 0.9985;
                vo.lp += (nz - vo.lp) * 0.3;
                return (vo.lp * vo.extra * 0.9 + Math.sin(TAU * 44 * t) * 0.3 * Math.sin(Math.PI * t / d)) * 0.8;
            }
            case PORTAL: {
                double u = t / d;
                double f = 60 + 1500 * u * u;
                vo.extra += (f + 40 * Math.sin(TAU * 7 * t)) / RATE;
                vo.lp += (nz - vo.lp) * (0.02 + 0.3 * u);
                double env = u < 0.8 ? Math.pow(u / 0.8, 1.3) : Math.max(0, 1 - (u - 0.8) / 0.2);
                return (Math.sin(TAU * vo.extra) * 0.5 + vo.lp * 2.0 + Math.sin(TAU * vo.extra * 0.5) * 0.3) * env * 0.55;
            }
            case SCREECH: {
                double u = t / d;
                double f = 900 + 1500 * Math.sin(Math.PI * Math.min(1, u * 1.1)) + 90 * Math.sin(TAU * 38 * t);
                vo.extra += f / RATE;
                double ph = vo.extra % 1.0;
                double saw = ph * 2 - 1;
                vo.lp += (nz - vo.lp) * 0.5;
                return (saw * 0.45 + Math.sin(TAU * vo.extra * 2) * 0.2 + vo.lp * 0.25) * Math.pow(Math.sin(Math.PI * u), 0.7) * 0.5;
            }
            case LAUGH: {
                double o = 0;
                for (int i = 0; i < 3; i++) {
                    double a = t - i * 0.3;
                    if (a < 0 || a > 0.22) continue;
                    double f0 = (270 - 25 * i) * (1 - 0.2 * a / 0.22) + 10 * Math.sin(TAU * 38 * a);
                    double env = Math.sin(Math.PI * a / 0.22);
                    for (int h = 1; h <= 9; h++) {
                        double fh = h * f0;
                        double w = Math.exp(-Math.pow((fh - 850) / 420, 2)) + 0.5 * Math.exp(-Math.pow((fh - 2400) / 500, 2));
                        o += Math.sin(TAU * fh * a) * w * 0.07 * env;
                    }
                    o += nz * 0.05 * env;
                }
                return o * 0.9;
            }
            default:
                return 0;
        }
    }
}

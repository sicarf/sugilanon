package sugilanon.audio;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.Random;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/**
 * DEV TOOL (not used while playing): makes the sounds that the supplied audio pack does not have, in the same format
 * (WAV, 16-bit, 44100 Hz, mono). Run once:  java sugilanon.audio.AudioGen src/sugilanon/audio
 * Everything is synthesised from sine tones and shaped noise with a fixed random seed, so the result is always the same.
 */
public final class AudioGen {
    private static final int SR = 44100;
    private static final double TAU = Math.PI * 2;
    private static Random rng = new Random(20261129);

    private AudioGen() { }

    // ------------------------------------------------------------------ building blocks
    private static double[] zeros(double sec) { return new double[(int) Math.round(sec * SR)]; }
    private static double t(int i) { return i / (double) SR; }

    private static double[] noise(double sec) {
        double[] x = zeros(sec);
        for (int i = 0; i < x.length; i++) x[i] = rng.nextGaussian() * 0.5;
        return x;
    }

    private static double[] lowpass(double[] x, double hz) {
        double a = 1 - Math.exp(-TAU * hz / SR), y = 0;
        double[] o = new double[x.length];
        for (int i = 0; i < x.length; i++) { y += (x[i] - y) * a; o[i] = y; }
        return o;
    }

    private static double[] highpass(double[] x, double hz) {
        double[] lp = lowpass(x, hz), o = new double[x.length];
        for (int i = 0; i < x.length; i++) o[i] = x[i] - lp[i];
        return o;
    }

    private static double[] band(double[] x, double lo, double hi) { return lowpass(highpass(lowpass(x, hi), lo), hi * 1.3); }

    /** envelope by a function of time */
    private interface Env { double at(double t); }
    private static double[] mul(double[] x, Env e) { for (int i = 0; i < x.length; i++) x[i] *= e.at(t(i)); return x; }
    private static double[] add(double[] a, double[] b, double at, double gain) {
        int off = (int) Math.round(at * SR);
        for (int i = 0; i < b.length && i + off < a.length; i++) if (i + off >= 0) a[i + off] += b[i] * gain;
        return a;
    }

    private static double[] tone(double sec, double hz) { return glide(sec, hz, hz, 0); }

    /** sine glide from f0 to f1 (exponential), with optional vibrato (depth in Hz, rate fixed 6 Hz) and a little 2nd harmonic */
    private static double[] glide(double sec, double f0, double f1, double vibrato) {
        double[] x = zeros(sec);
        double ph = 0;
        for (int i = 0; i < x.length; i++) {
            double u = i / (double) x.length, f = f0 * Math.pow(f1 / f0, u) + vibrato * Math.sin(TAU * 6 * t(i));
            ph += TAU * f / SR;
            x[i] = Math.sin(ph) + 0.18 * Math.sin(2 * ph);
        }
        return x;
    }

    private static double[] bell(double sec, double hz, double decay) {
        double[] x = zeros(sec);
        for (int i = 0; i < x.length; i++) {
            double tt = t(i);
            x[i] = (Math.sin(TAU * hz * tt) + 0.36 * Math.sin(TAU * hz * 2.01 * tt) * Math.exp(-tt * 2.2) + 0.14 * Math.sin(TAU * hz * 3.98 * tt) * Math.exp(-tt * 5)) * Math.exp(-tt * decay);
        }
        return x;
    }

    private static double[] saw(double sec, double hz, int harmonics) {
        double[] x = zeros(sec);
        for (int h = 1; h <= harmonics; h++) for (int i = 0; i < x.length; i++) x[i] += Math.sin(TAU * hz * h * t(i)) / h;
        return x;
    }

    private static double[] rumble(double sec, double hz) { return lowpass(noise(sec), hz); }

    private static double smooth(double v) { v = Math.max(0, Math.min(1, v)); return v * v * (3 - 2 * v); }

    // ------------------------------------------------------------------ output
    private static void save(File dir, String name, double[] x, double peak, boolean loop) throws Exception {
        double max = 1e-9;
        for (double v : x) max = Math.max(max, Math.abs(v));
        double g = peak / max;
        byte[] data = new byte[x.length * 2];
        int a = loop ? 0 : (int) (0.004 * SR), r = loop ? 0 : Math.min(x.length / 2, (int) (0.012 * SR));
        for (int i = 0; i < x.length; i++) {
            double v = x[i] * g;
            if (i < a) v *= i / (double) a;
            if (i >= x.length - r) v *= (x.length - 1 - i) / (double) r;
            short s = (short) Math.round(Math.max(-1, Math.min(1, v)) * 32767);
            data[2 * i] = (byte) s;
            data[2 * i + 1] = (byte) (s >> 8);
        }
        AudioFormat fmt = new AudioFormat(SR, 16, 1, true, false);
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(data), fmt, x.length), AudioFileFormat.Type.WAVE, new File(dir, name + ".wav"));
        System.out.printf("  %-22s %.2fs%n", name, x.length / (double) SR);
    }

    /** a seamless loop: the end is faded into the beginning */
    private static double[] loop(double[] raw, double fadeSec) {
        int fade = (int) (fadeSec * SR), len = raw.length - fade;
        double[] o = new double[len];
        for (int i = 0; i < len; i++) {
            double w = i < fade ? i / (double) fade : 1;
            o[i] = raw[i] * w + (i < fade ? raw[len + i] * (1 - w) : 0);
        }
        return o;
    }


    // ------------------------------------------------------------------ creature voices
    /** A voice: a buzzing source (pitch contour f(u), u = 0..1) shaped by two vowel-like resonances, with grit and optional shake. */
    private interface Pitch { double at(double u); }
    private static double[] voice(double sec, Pitch pitch, double f1, double f2, double grit, double shake, int harmonics) {
        double[] src = zeros(sec);
        double ph = 0;
        for (int i = 0; i < src.length; i++) {
            double u = i / (double) src.length, f = pitch.at(u) * (1 + shake * Math.sin(TAU * 7 * t(i)) * 0.03);
            ph += TAU * f / SR;
            double v = 0;
            for (int h = 1; h <= harmonics; h++) v += Math.sin(ph * h) / h;
            src[i] = v * (1 + grit * rng.nextGaussian());
        }
        double[] a = band(src, f1 * 0.75, f1 * 1.3), b = band(src, f2 * 0.75, f2 * 1.3), o = zeros(sec);
        for (int i = 0; i < o.length; i++) o[i] = a[i] * 1.0 + b[i] * 0.7 + src[i] * 0.08;
        return o;
    }

    private static double[] drive(double[] x, double k) {
        double n = Math.tanh(k);
        for (int i = 0; i < x.length; i++) x[i] = Math.tanh(x[i] * k) / n;
        return x;
    }

    /** copies of the sound arriving later and quieter: a scary cave-like echo */
    private static double[] echo(double[] x, double delay, double gain, int times) {
        double[] o = new double[x.length + (int) (delay * SR * times)];
        for (int k = 0; k <= times; k++) add(o, x, delay * k, Math.pow(gain, k));
        return o;
    }

    private static Env swell(double len) { return s -> Math.pow(Math.sin(Math.PI * Math.min(1, s / len)), 1.3); }
    private static Env hit(double rate) { return s -> Math.min(1, s / 0.006) * Math.exp(-s * rate); }

    private static void creatureVoices(File sfx) throws Exception {
        final double L = 0.8;                                   // these are meant to be loud and frightening
        rng = new Random(9001);
        // ---- ASWANG: a wet rasp, a cackle, a shriek
        {
            double[] x = mul(band(noise(1.4), 300, 2600), s -> Math.pow(Math.sin(Math.PI * Math.min(1, s / 0.65)), 2) + (s > 0.7 ? Math.pow(Math.sin(Math.PI * Math.min(1, (s - 0.7) / 0.65)), 2) : 0));
            add(x, mul(voice(1.4, u -> 85 + 15 * Math.sin(u * 18), 300, 800, 0.4, 1, 8), swell(1.4)), 0, 0.5);
            save(sfx, "aswang_idle_1", x, L, false);
            double[] c = zeros(1.2);
            for (int k = 0; k < 4; k++) { final int kk = k; add(c, mul(voice(0.16, u -> 420 - 140 * u - 40 * kk, 700, 1700, 0.25, 0, 10), hit(9)), k * 0.21, 1); }
            drive(c, 2.2);
            save(sfx, "aswang_idle_2", c, L, false);
            double[] h = mul(voice(0.65, u -> 1000 - 650 * u, 900, 2400, 0.35, 1, 12), s -> Math.min(1, s / 0.02) * Math.exp(-s * 2.6));
            add(h, mul(highpass(noise(0.65), 1800), swell(0.65)), 0, 0.35);
            drive(h, 2.5);
            save(sfx, "aswang_hurt", h, L, false);
            double[] d = zeros(1.5);
            add(d, mul(voice(1.4, u -> 760 - 640 * u + 30 * Math.sin(u * 60), 800, 2200, 0.4, 1, 12), s -> Math.min(1, s / 0.02) * Math.exp(-s * 1.7)), 0, 1);
            add(d, mul(band(noise(1.4), 300, 1500), s -> Math.exp(-s * 2.4) * (0.5 + 0.5 * Math.sin(TAU * 18 * s))), 0.1, 0.5);
            drive(d, 2.2);
            save(sfx, "aswang_death", d, L, false);
            double[] a = mul(highpass(noise(0.75), 2200), swell(0.7));
            add(a, mul(voice(0.7, u -> 1100 + 800 * u, 1300, 3000, 0.3, 1, 12), swell(0.7)), 0, 0.8);
            drive(a, 2.6);
            save(sfx, "aswang_attack", a, L, false);
        }
        // ---- MULTO (ghost): moans, whispers, wails with echo
        {
            double[] m = mul(voice(1.6, u -> 230 - 40 * u + 6 * Math.sin(u * 30), 320, 800, 0.05, 1, 6), swell(1.6));
            save(sfx, "ghost_idle_1", echo(m, 0.22, 0.4, 3), 0.7, false);
            double[] w = zeros(1.5);
            for (int k = 0; k < 4; k++) add(w, mul(highpass(noise(0.3), 1500), swell(0.3)), k * 0.33, 0.8);
            add(w, mul(band(noise(1.5), 500, 2200), swell(1.5)), 0, 0.2);
            save(sfx, "ghost_idle_2", w, 0.6, false);
            double[] h = mul(voice(0.7, u -> 380 + 700 * u, 600, 1800, 0.05, 1.5, 8), swell(0.7));
            save(sfx, "ghost_hurt", echo(h, 0.12, 0.45, 2), L, false);
            double[] d = mul(voice(1.6, u -> 900 - 700 * u, 500, 1500, 0.05, 2, 8), s -> Math.exp(-s * 1.8) * Math.min(1, s / 0.03));
            save(sfx, "ghost_death", echo(d, 0.2, 0.5, 3), L, false);
            double[] a = mul(voice(0.9, u -> 700 + 900 * Math.sin(Math.PI * u * 0.8), 900, 2500, 0.2, 2, 12), swell(0.9));
            drive(a, 2.4);
            save(sfx, "ghost_attack", echo(a, 0.1, 0.4, 2), L, false);
        }
        // ---- TIKTIK: clicking, squeals
        {
            double[] c = zeros(0.9);
            for (int k = 0; k < 6; k++) add(c, mul(tone(0.03, 2300 + 120 * (k % 2)), hit(70)), k * (0.1 + 0.012 * k), 1);
            add(c, mul(highpass(noise(0.9), 3000), s -> 0.1 * Math.pow(Math.abs(Math.sin(TAU * 5 * s)), 3)), 0, 1);
            save(sfx, "tiktik_idle", c, L, false);
            double[] h = mul(glide(0.45, 3200, 1500, 80), hit(5));
            add(h, mul(highpass(noise(0.45), 3500), hit(12)), 0, 0.3);
            save(sfx, "tiktik_hurt", h, L, false);
            double[] d = zeros(0.9);
            for (int k = 0; k < 5; k++) add(d, mul(tone(0.03, 2300 - 200 * k), hit(70)), k * (0.07 + 0.05 * k), 1);
            add(d, mul(glide(0.7, 1800, 220, 60), s -> Math.exp(-s * 4)), 0.05, 0.6);
            save(sfx, "tiktik_death", d, L, false);
        }
        // ---- MANANANGGAL: shrieks and wet wings
        {
            double[] i1 = mul(band(noise(1.2), 400, 3000), s -> 0.6 + 0.4 * Math.sin(TAU * 11 * s));
            mul(i1, swell(1.2));
            add(i1, mul(voice(1.2, u -> 520 + 160 * Math.sin(u * 9), 700, 1800, 0.3, 2, 10), swell(1.2)), 0, 0.5);
            save(sfx, "manananggal_idle", i1, L, false);
            double[] a = mul(voice(0.9, u -> 1200 + 1300 * u, 1500, 3200, 0.3, 2.5, 14), s -> Math.min(1, s / 0.03) * Math.exp(-s * 1.2));
            add(a, mul(highpass(noise(0.9), 2500), swell(0.9)), 0, 0.3);
            drive(a, 2.8);
            save(sfx, "manananggal_attack", a, L, false);
            double[] h = mul(voice(0.55, u -> 1700 - 600 * u, 1600, 3000, 0.3, 1, 12), hit(4.5));
            drive(h, 2.4);
            save(sfx, "manananggal_hurt", h, L, false);
            double[] d = zeros(1.6);
            add(d, mul(voice(1.5, u -> 2000 - 1750 * u, 1500, 2800, 0.35, 2, 14), s -> Math.min(1, s / 0.03) * Math.exp(-s * 1.7)), 0, 1);
            add(d, mul(band(noise(1.5), 300, 1800), s -> Math.exp(-s * 2) * (0.5 + 0.5 * Math.sin(TAU * 14 * s))), 0.2, 0.5);
            drive(d, 2.4);
            save(sfx, "manananggal_death", d, L, false);
        }
        // ---- BABOY RAMO: grunts and squeals
        {
            double[] g = zeros(0.85);
            for (int k = 0; k < 2; k++) {
                add(g, mul(band(noise(0.22), 200, 2200), swell(0.22)), k * 0.3, 0.9);
                add(g, mul(voice(0.26, u -> 95 - 15 * u, 250, 700, 0.3, 0, 8), swell(0.26)), k * 0.3, 0.7);
            }
            save(sfx, "boar_idle", g, L, false);
            double[] h = mul(voice(0.5, u -> 950 - 350 * u, 1100, 2200, 0.25, 4, 10), hit(4));
            drive(h, 2.2);
            save(sfx, "boar_hurt", h, L, false);
            double[] d = zeros(1.1);
            add(d, mul(voice(1.0, u -> 1000 - 850 * u, 1000, 2000, 0.3, 4, 10), s -> Math.min(1, s / 0.02) * Math.exp(-s * 2.5)), 0, 1);
            add(d, mul(band(noise(0.9), 200, 1500), s -> Math.exp(-s * 3) * (0.5 + 0.5 * Math.sin(TAU * 16 * s))), 0.2, 0.5);
            save(sfx, "boar_death", d, L, false);
        }
        // ---- TIKBALANG: horse snorts, hooves, whinnies
        {
            double[] i1 = zeros(1.4);
            add(i1, mul(band(noise(0.4), 150, 1800), swell(0.4)), 0, 1.0);
            add(i1, mul(band(noise(0.3), 150, 1500), swell(0.3)), 0.45, 0.8);
            for (int k = 0; k < 3; k++) add(i1, mul(tone(0.12, 92), hit(30)), 0.85 + k * 0.17, 0.8);
            save(sfx, "tikbalang_idle", i1, L, false);
            double[] a = mul(voice(0.8, u -> 1000 - 250 * u + 40 * Math.sin(u * 90), 900, 2400, 0.25, 3, 12), s -> Math.min(1, s / 0.02) * Math.exp(-Math.max(0, s - 0.3) * 3));
            add(a, mul(saw(0.7, 80, 8), swell(0.7)), 0, 0.3);
            drive(a, 2.4);
            save(sfx, "tikbalang_attack", a, L, false);
            double[] h = mul(voice(0.6, u -> 1500 - 900 * u, 1000, 2600, 0.2, 3, 12), hit(4.5));
            drive(h, 2.2);
            save(sfx, "tikbalang_hurt", h, L, false);
            double[] d = zeros(2.0);
            add(d, mul(voice(1.7, u -> 1450 - 1300 * u * u, 900, 2400, 0.25, 4, 12), s -> Math.min(1, s / 0.03) * Math.exp(-s * 1.4)), 0, 1);
            add(d, mul(band(noise(0.5), 150, 1500), swell(0.5)), 1.4, 0.8);
            add(d, mul(glide(0.3, 90, 35, 0), hit(8)), 1.75, 1.2);
            drive(d, 2.0);
            save(sfx, "tikbalang_death", d, L, false);
        }
        // ---- KAPRE: a chuckle, a booming laugh, grunts, a dying groan
        {
            double[] c = zeros(1.9);
            for (int k = 0; k < 3; k++) add(c, mul(voice(0.3, u -> 82 - 8 * u, 260, 700, 0.15, 0, 10), swell(0.3)), 0.1 + k * 0.4, 1);
            add(c, mul(band(noise(1.9), 250, 1600), s -> 0.15 * Math.pow(Math.max(0, Math.sin(TAU * 0.5 * s)), 2)), 0, 1);
            save(sfx, "kapre_idle", c, L, false);
            double[] l = zeros(2.4);
            for (int k = 0; k < 5; k++) { final int kk = k; add(l, mul(voice(0.3, u -> 105 - 6 * kk - 12 * u, 620, 1100, 0.2, 0, 12), hit(5.5)), 0.05 + k * 0.33, 1 - k * 0.06); }
            add(l, mul(rumble(2.4, 130), s -> Math.exp(-s * 1.1)), 0, 2.4);
            save(sfx, "kapre_laugh", echo(l, 0.16, 0.35, 2), 0.82, false);
            double[] h = mul(voice(0.9, u -> 125 - 55 * u, 450, 900, 0.3, 2, 14), s -> Math.min(1, s / 0.02) * Math.exp(-s * 3));
            add(h, mul(band(noise(0.9), 150, 1300), hit(6)), 0, 0.5);
            drive(h, 2.2);
            save(sfx, "kapre_hurt", h, L, false);
            double[] d = zeros(2.8);
            add(d, mul(voice(2.4, u -> 125 - 85 * u, 400, 800, 0.35, 2, 14), s -> Math.min(1, s / 0.03) * Math.exp(-s * 1.1)), 0, 1);
            add(d, mul(rumble(2.8, 100), s -> Math.exp(-s * 0.9)), 0.2, 3.0);
            for (int k = 0; k < 16; k++) add(d, mul(band(noise(0.05), 600, 4000), hit(70)), 0.6 + rng.nextDouble() * 1.9, 0.3);
            drive(d, 1.8);
            save(sfx, "kapre_death", d, 0.82, false);
        }
    }

    // ------------------------------------------------------------------ the sounds
    public static void main(String[] args) throws Exception {
        File sfx = new File(args.length > 0 ? args[0] : "src/sugilanon/audio", "sfx"), amb = new File(sfx.getParentFile(), "ambience");
        sfx.mkdirs(); amb.mkdirs();
        final double P = 0.56;

        for (int v = 1; v <= 2; v++) {                                                       // stone steps: a dry click and a low knock
            rng = new Random(100 + v);
            double[] x = mul(band(noise(0.14), 500, 3200), s -> Math.exp(-s * 55));
            add(x, mul(tone(0.14, v == 1 ? 118 : 104), s -> Math.exp(-s * 38)), 0, 0.9);
            save(sfx, "footstep_stone_" + v, x, 0.5, false);
        }
        rng = new Random(7);
        save(sfx, "dash", mul(band(noise(0.28), 500, 4200), s -> Math.pow(Math.sin(Math.PI * Math.min(1, s / 0.28)), 1.4) ), P, false);
        {   // the Espada: a whoosh with a shining ring
            double[] x = mul(band(noise(0.4), 600, 5000), s -> Math.pow(Math.sin(Math.PI * Math.min(1, s / 0.34)), 1.3));
            add(x, mul(bell(0.4, 2093, 7), s -> 1), 0.07, 0.45);
            add(x, mul(bell(0.4, 3136, 9), s -> 1), 0.10, 0.28);
            add(x, mul(glide(0.3, 700, 1800, 20), s -> Math.sin(Math.PI * Math.min(1, s / 0.3))), 0.02, 0.22);
            save(sfx, "panday_swing", x, P, false);
        }
        {   // slash wave: a rising crescent of air
            double[] x = mul(band(noise(0.5), 800, 6500), s -> Math.pow(Math.min(1, s / 0.12), 1.5) * Math.exp(-s * 5));
            add(x, mul(glide(0.45, 500, 2100, 0), s -> Math.min(1, s / 0.05) * Math.exp(-s * 6)), 0, 0.5);
            save(sfx, "slash_wave", x, P, false);
        }
        {   // holy burst: a deep pulse and a bright bloom
            double[] x = mul(glide(1.1, 95, 38, 0), s -> Math.exp(-s * 4.5));
            add(x, mul(band(noise(0.5), 300, 5000), s -> Math.exp(-s * 8)), 0, 0.7);
            double[] notes = { 659, 880, 1319, 1760 };
            for (int i = 0; i < notes.length; i++) add(x, bell(1.0, notes[i], 4), 0.03 + i * 0.03, 0.4 - i * 0.05);
            save(sfx, "holy_burst", x, P, false);
        }
        {   // blade slam: leap
            double[] x = mul(band(noise(0.36), 300, 3000), s -> Math.sin(Math.PI * Math.min(1, s / 0.36)));
            add(x, mul(glide(0.34, 180, 520, 0), s -> Math.sin(Math.PI * Math.min(1, s / 0.34))), 0, 0.6);
            save(sfx, "slam_leap", x, P, false);
        }
        {   // blade slam: impact
            double[] x = mul(glide(1.4, 120, 32, 0), s -> Math.exp(-s * 3.2));
            add(x, mul(band(noise(0.4), 200, 6000), s -> Math.exp(-s * 14)), 0, 1.1);
            add(x, mul(rumble(1.4, 160), s -> Math.exp(-s * 2.4)), 0.02, 3.5);
            add(x, bell(1.3, 1047, 3.2), 0.0, 0.5);
            add(x, bell(1.0, 1568, 4.5), 0.02, 0.28);
            save(sfx, "slam_impact", x, 0.62, false);
        }
        {   // mana potion
            double[] x = zeros(0.9);
            add(x, mul(glide(0.22, 260, 120, 0), s -> Math.sin(Math.PI * Math.min(1, s / 0.22))), 0, 1);
            add(x, mul(glide(0.12, 300, 700, 0), s -> Math.sin(Math.PI * Math.min(1, s / 0.12))), 0.12, 0.5);
            add(x, bell(0.6, 880, 5), 0.3, 0.6);
            add(x, bell(0.5, 1175, 6), 0.38, 0.5);
            save(sfx, "mana_drink", x, P, false);
        }
        {   // xp orb
            double[] x = bell(0.2, 1568, 16);
            add(x, bell(0.16, 2349, 22), 0.02, 0.5);
            save(sfx, "xp_orb", x, 0.42, false);
        }
        {   // level up
            double[] n = { 523, 659, 784, 1047, 1319 };
            double[] x = zeros(1.9);
            for (int i = 0; i < n.length; i++) add(x, bell(1.2, n[i], 3.2), i * 0.1, 0.7);
            add(x, mul(saw(1.4, 262, 5), s -> Math.exp(-s * 2.2) * Math.min(1, s / 0.2)), 0.08, 0.12);
            add(x, bell(1.4, 2093, 3), 0.5, 0.35);
            save(sfx, "level_up", x, P, false);
        }
        {   // ghost: a wail that slides up and down
            double[] x = zeros(1.1);
            double ph = 0;
            for (int i = 0; i < x.length; i++) {
                double u = i / (double) x.length, f = 430 + 420 * Math.sin(Math.PI * u) + 16 * Math.sin(TAU * 6.5 * t(i));
                ph += TAU * f / SR;
                x[i] = Math.sin(ph) + 0.4 * Math.sin(2 * ph) + 0.15 * Math.sin(3 * ph);
            }
            mul(x, s -> Math.pow(Math.sin(Math.PI * Math.min(1, s / 1.1)), 1.2));
            add(x, mul(band(noise(1.1), 900, 3500), s -> Math.sin(Math.PI * Math.min(1, s / 1.1))), 0, 0.35);
            save(sfx, "ghost_alert", x, P, false);
        }
        {   // boar: two snorts and a growl
            double[] x = zeros(0.75);
            for (int k = 0; k < 2; k++) add(x, mul(band(noise(0.22), 250, 2400), s -> Math.sin(Math.PI * Math.min(1, s / 0.22))), k * 0.2, 0.9);
            add(x, mul(saw(0.5, 88, 6), s -> Math.sin(Math.PI * Math.min(1, s / 0.5))), 0.2, 0.35);
            save(sfx, "boar_charge", x, P, false);
        }
        {   // claw swipe
            double[] x = mul(band(noise(0.2), 1500, 7000), s -> Math.pow(Math.sin(Math.PI * Math.min(1, s / 0.18)), 1.8));
            add(x, mul(band(noise(0.08), 3000, 9000), s -> Math.exp(-s * 40)), 0.07, 0.6);
            save(sfx, "claw_swipe", x, 0.5, false);
        }
        {   // kapre smash
            double[] x = mul(glide(1.3, 75, 28, 0), s -> Math.exp(-s * 2.8));
            add(x, mul(band(noise(0.35), 150, 5000), s -> Math.exp(-s * 12)), 0, 1.2);
            add(x, mul(rumble(1.3, 120), s -> Math.exp(-s * 2.0)), 0.03, 4.0);
            for (int i = 0; i < 14; i++) add(x, mul(band(noise(0.05), 800, 4000), s -> Math.exp(-s * 70)), 0.18 + rng.nextDouble() * 0.9, 0.35);
            save(sfx, "kapre_smash", x, 0.64, false);
        }
        {   // cigar smoke breath
            double[] x = mul(band(noise(0.95), 250, 1800), s -> Math.pow(Math.sin(Math.PI * Math.min(1, s / 0.95)), 1.6));
            add(x, mul(tone(0.95, 62), s -> Math.sin(Math.PI * Math.min(1, s / 0.95))), 0, 0.5);
            save(sfx, "smoke_puff", x, P, false);
        }
        {   // soil wave
            double[] x = mul(rumble(0.95, 260), s -> Math.min(1, s / 0.1) * Math.exp(-s * 2.4));
            add(x, mul(band(noise(0.9), 200, 2200), s -> Math.exp(-s * 5)), 0, 0.5);
            add(x, mul(glide(0.9, 90, 48, 0), s -> Math.exp(-s * 3.5)), 0, 0.55);
            save(sfx, "soil_wave", x, P, false);
        }
        {   // baliktad curse: two tones a whisker apart sliding down, with a whisper
            double[] x = mul(glide(1.3, 392, 196, 12), s -> Math.min(1, s / 0.1) * Math.exp(-s * 1.4));
            add(x, mul(glide(1.3, 415, 207, 12), s -> Math.min(1, s / 0.1) * Math.exp(-s * 1.4)), 0, 0.9);
            add(x, mul(highpass(noise(1.3), 2500), s -> Math.pow(Math.abs(Math.sin(TAU * 2.2 * s)), 1.5) * Math.sin(Math.PI * Math.min(1, s / 1.3))), 0, 0.5);
            add(x, bell(1.0, 311, 3), 0.0, 0.25);
            save(sfx, "curse_cast", x, P, false);
        }
        {   // tikbalang whinny
            double[] x = zeros(1.05);
            double ph = 0;
            for (int i = 0; i < x.length; i++) {
                double u = i / (double) x.length;
                double f = u < 0.25 ? 520 + 900 * u / 0.25 : 1420 - 760 * (u - 0.25) / 0.75;
                f += 40 * Math.sin(TAU * 17 * t(i));
                ph += TAU * f / SR;
                x[i] = Math.sin(ph) + 0.5 * Math.sin(2 * ph) + 0.3 * Math.sin(3 * ph) + 0.12 * Math.sin(5 * ph);
            }
            mul(x, s -> Math.min(1, s / 0.04) * Math.exp(-Math.max(0, s - 0.5) * 2.6));
            add(x, mul(band(noise(1.05), 700, 4000), s -> Math.exp(-s * 2.2)), 0, 0.3);
            save(sfx, "tikbalang_neigh", x, P, false);
        }
        {   // kapre roar
            double[] x = mul(saw(1.5, 72, 10), s -> Math.min(1, s / 0.12) * Math.exp(-Math.max(0, s - 0.6) * 1.8));
            add(x, mul(band(noise(1.5), 120, 1500), s -> Math.min(1, s / 0.1) * Math.exp(-s * 1.4)), 0, 0.9);
            add(x, mul(rumble(1.5, 90), s -> Math.exp(-s * 1.2)), 0, 3.0);
            save(sfx, "kapre_roar", x, 0.62, false);
        }
        {   // summon: a swirl that rises, then a cluster of dark bells
            double[] x = mul(band(noise(1.0), 300, 3500), s -> Math.pow(Math.min(1, s / 0.8), 2) * Math.exp(-Math.max(0, s - 0.8) * 12));
            add(x, mul(glide(0.9, 110, 440, 0), s -> Math.min(1, s / 0.9)), 0, 0.5);
            add(x, bell(0.9, 233, 3), 0.7, 0.5);
            add(x, bell(0.8, 311, 3.5), 0.72, 0.4);
            save(sfx, "summon", x, P, false);
        }
        {   // mushroom pop (the house springs up) and hide
            double[] x = zeros(0.42);
            add(x, mul(glide(0.16, 180, 720, 0), s -> Math.exp(-s * 12)), 0, 1);
            add(x, mul(band(noise(0.04), 1000, 6000), s -> Math.exp(-s * 90)), 0.0, 0.7);
            add(x, bell(0.3, 1319, 9), 0.1, 0.4);
            save(sfx, "mushroom_pop", x, P, false);
            double[] y = mul(glide(0.3, 620, 170, 0), s -> Math.sin(Math.PI * Math.min(1, s / 0.3)) * Math.exp(-s * 2));
            add(y, mul(band(noise(0.18), 300, 2500), s -> Math.exp(-s * 18)), 0.1, 0.4);
            save(sfx, "mushroom_hide", y, 0.5, false);
        }
        {   // dialogue blip and opening
            double[] x = mul(tone(0.045, 760), s -> Math.min(1, s / 0.004) * Math.exp(-s * 70));
            save(sfx, "dialogue_blip", x, 0.30, false);
            double[] o = mul(band(noise(0.26), 500, 4000), s -> Math.sin(Math.PI * Math.min(1, s / 0.26)));
            add(o, mul(glide(0.2, 330, 620, 0), s -> Math.sin(Math.PI * Math.min(1, s / 0.2))), 0.02, 0.35);
            save(sfx, "dialogue_open", o, 0.42, false);
        }
        {   // book page and discovery
            double[] x = zeros(0.32);
            add(x, mul(band(noise(0.16), 1800, 7000), s -> Math.sin(Math.PI * Math.min(1, s / 0.16))), 0, 1);
            add(x, mul(band(noise(0.1), 2500, 8000), s -> Math.sin(Math.PI * Math.min(1, s / 0.1))), 0.17, 0.7);
            save(sfx, "book_page", x, 0.45, false);
            double[] n = { 784, 988, 1175, 1568, 1976 };
            double[] d = zeros(1.0);
            for (int i = 0; i < n.length; i++) add(d, bell(0.7, n[i], 6), i * 0.075, 0.6);
            save(sfx, "book_discover", d, P, false);
        }
        {   // falling into a pit
            double[] x = mul(glide(0.9, 1000, 140, 0), s -> Math.exp(-s * 2.6));
            add(x, mul(band(noise(0.9), 300, 3000), s -> Math.exp(-s * 3) * 0.5), 0, 0.5);
            save(sfx, "pit_fall", x, P, false);
        }
        {   // reward received
            double[] x = zeros(1.4);
            add(x, bell(1.4, 1047, 2.6), 0.0, 0.6);
            add(x, bell(1.3, 1319, 2.8), 0.05, 0.5);
            add(x, bell(1.2, 1568, 3), 0.1, 0.5);
            double[] sp = { 2093, 2637, 3136, 2637, 3520 };
            for (int i = 0; i < sp.length; i++) add(x, bell(0.4, sp[i], 10), 0.25 + i * 0.07, 0.3);
            add(x, mul(band(noise(1.0), 4000, 9000), s -> Math.exp(-s * 4)), 0.1, 0.12);
            save(sfx, "reward_get", x, P, false);
        }

        // ---- ambience loops (16 s, seamless)
        {   // crystal cave: deep air, a slow hum and water drips
            rng = new Random(501);
            double fade = 2.0, len = 16 + fade;
            double[] x = mul(lowpass(noise(len), 380), s -> 0.9 + 0.1 * Math.sin(TAU * 0.125 * s));
            add(x, mul(tone(len, 55), s -> 0.12 * (0.7 + 0.3 * Math.sin(TAU * 0.0625 * s))), 0, 1);
            add(x, mul(tone(len, 82.4), s -> 0.06 * (0.7 + 0.3 * Math.sin(TAU * 0.0625 * s + 1))), 0, 1);
            add(x, mul(tone(len, 1318.5), s -> 0.01 * (0.5 + 0.5 * Math.sin(TAU * 0.25 * s))), 0, 1);
            double at = 0.7;
            while (at < len - 0.5) { add(x, bell(0.5, 1500 + rng.nextInt(1600), 14 + rng.nextInt(10)), at, 0.05 + rng.nextDouble() * 0.05); at += 1.4 + rng.nextDouble() * 2.6; }
            save(amb, "cave_loop", loop(x, fade), 0.22, true);
        }
        {   // blood moon: a heavy beating drone, a far wind and a faint heartbeat
            rng = new Random(502);
            double fade = 2.0, len = 16 + fade;
            double[] x = mul(lowpass(noise(len), 220), s -> 0.9 + 0.1 * Math.sin(TAU * 0.25 * s));
            add(x, mul(saw(len, 49, 4), s -> 0.05), 0, 1);
            add(x, mul(saw(len, 49.7, 4), s -> 0.05), 0, 1);
            add(x, mul(band(noise(len), 400, 1400), s -> 0.12 * Math.pow(0.5 + 0.5 * Math.sin(TAU * 0.0625 * s), 3)), 0, 1);
            double beat = 0.2;
            while (beat < len - 1) { add(x, mul(tone(0.2, 55), s -> Math.exp(-s * 18)), beat, 0.5); add(x, mul(tone(0.2, 48), s -> Math.exp(-s * 20)), beat + 0.22, 0.35); beat += 1.2; }
            for (int i = 0; i < 18; i++) add(x, mul(band(noise(0.03), 1500, 6000), s -> Math.exp(-s * 100)), rng.nextDouble() * (len - 0.1), 0.05);
            save(amb, "blood_moon_loop", loop(x, fade), 0.22, true);
        }
        creatureVoices(sfx);
        System.out.println("done");
    }
}

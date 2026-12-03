package sugilanon.audio;

import sugilanon.core.GameSettings;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * THE MIXER. One daemon thread mixes every playing sound into a small buffer of the sound card, 11 ms at a time, so a sound that is
 * asked for starts within about 50 ms and never blocks the game. The game thread only puts requests in a queue
 * (ConcurrentLinkedQueue = a thread-safe FIFO queue); the mixer takes them at the start of each chunk.
 * Loops wrap around sample-exactly, music and ambience fade smoothly into each other, and a "duck" lowers the music for pauses and talks.
 * If there is no sound card the engine simply stays silent: the game never fails because of audio.
 */
public final class AudioEngine {
    static final int RATE = 44100, CHUNK = 512, MAX_SFX = 28;
    private enum Bus { SFX, MUSIC, AMBIENCE }

    /** A WAV decoded once into memory. */
    private static final class Sample {
        final short[] pcm;
        Sample(short[] pcm) { this.pcm = pcm; }
    }

    private static final class Voice {
        Sample sample;
        Bus bus;
        double pos, step = 1, gain, target, ramp;           // ramp = change of gain per sample
        boolean loop, dying;
        Object key;                                          // the Track (or Cue) it plays
    }

    private final Map<String, Sample> cache = new java.util.concurrent.ConcurrentHashMap<>();
    private final ConcurrentLinkedQueue<Runnable> requests = new ConcurrentLinkedQueue<>();
    private final List<Voice> voices = new ArrayList<>();
    private final Map<Cue, Long> lastPlayed = new EnumMap<>(Cue.class);
    private final java.util.Set<String> reported = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private volatile double musicVolume = 1, sfxVolume = 1, duckTarget = 1;
    private volatile boolean running = true, available;
    private double duck = 1, master;
    private Voice music, ambience;
    private SourceDataLine line;
    private Thread thread;
    private long frames;

    /** @param openDevice false = render into memory only (tests) */
    public AudioEngine(boolean openDevice) {
        if (!openDevice) { available = true; return; }
        try {
            AudioFormat fmt = new AudioFormat(RATE, 16, 1, true, false);
            line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt, CHUNK * 2 * 4);                                // a small buffer = low delay
            line.start();
            available = true;
            thread = new Thread(this::run, "game-audio");
            thread.setDaemon(true);
            thread.setPriority(Thread.MAX_PRIORITY - 1);
            thread.start();
        } catch (Throwable t) {
            available = false;
            report("no sound device: " + t);
        }
    }

    public boolean isAvailable() { return available; }

    // ------------------------------------------------------------------ loading
    private void report(String message) { if (reported.add(message)) System.err.println("[audio] " + message); }

    /** Decodes a WAV from the audio folder of the project once; returns null (and says so once) if it cannot be read. */
    private Sample sample(String file) {
        Sample s = cache.get(file);
        if (s != null) return s;
        synchronized (cache) {
            s = cache.get(file);
            if (s != null) return s;
            try (InputStream raw = AudioEngine.class.getResourceAsStream("/sugilanon/audio/" + file + ".wav")) {
                if (raw == null) { report("missing sound file " + file + ".wav"); return null; }
                try (AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
                    AudioFormat f = in.getFormat();
                    if (f.getEncoding() != AudioFormat.Encoding.PCM_SIGNED || f.getSampleSizeInBits() != 16 || f.getChannels() != 1
                            || (int) f.getSampleRate() != RATE || f.isBigEndian()) {
                        report("unsupported format in " + file + ".wav: " + f);
                        return null;
                    }
                    ByteArrayOutputStream bytes = new ByteArrayOutputStream(1 << 16);
                    byte[] buf = new byte[8192];
                    for (int n; (n = in.read(buf)) > 0; ) bytes.write(buf, 0, n);
                    byte[] b = bytes.toByteArray();
                    short[] pcm = new short[b.length / 2];
                    for (int i = 0; i < pcm.length; i++) pcm[i] = (short) ((b[2 * i] & 0xFF) | (b[2 * i + 1] << 8));
                    s = new Sample(pcm);
                    cache.put(file, s);
                    return s;
                }
            } catch (Throwable t) {
                report("cannot read " + file + ".wav: " + t);
                return null;
            }
        }
    }

    /** Loads everything now (called on a background thread at start so the first play never has to wait for the disk). */
    public void preload() {
        for (Cue c : Cue.values()) sample(c.file);
        for (Track t : Track.values()) sample(t.file);
    }

    /** true when all files could be decoded (used by the self-test). */
    public int loadedCount() { return cache.size(); }

    // ------------------------------------------------------------------ requests from the game thread
    /** @param volume 0..1 scale on top of the cue's own gain. Returns false if it was not started (cooldown, silent, missing file). */
    public boolean play(Cue cue, double volume) {
        if (!available || volume <= 0.01) return false;
        long now = System.nanoTime() / 1_000_000;
        synchronized (lastPlayed) {
            Long last = lastPlayed.get(cue);
            if (last != null && now - last < cue.cooldownMs) return false;
            lastPlayed.put(cue, now);
        }
        Sample s = sample(cue.file);
        if (s == null) return false;
        final double g = cue.gain * Math.min(1, volume);
        final double pitch = cue.pitch == 0 ? 1 : 1 + (Math.random() * 2 - 1) * cue.pitch;
        requests.add(() -> startSfx(cue, s, g, pitch));
        return true;
    }

    public void music(Track track, double fadeSeconds) { request(Bus.MUSIC, track, fadeSeconds); }
    public void ambience(Track track, double fadeSeconds) { request(Bus.AMBIENCE, track, fadeSeconds); }

    private void request(Bus bus, Track track, double fade) {
        if (!available) return;
        Sample s = track == null ? null : sample(track.file);
        if (track != null && s == null) return;
        requests.add(() -> changeLoop(bus, track, s, fade));
    }

    /** 1 = normal, 0.35 = quieter music and air (pause, conversation). Only the music is lowered, never the effects. */
    public void duck(double level) { duckTarget = Math.max(0, Math.min(1, level)); }
    public void setMusicVolume(double v) { musicVolume = Math.max(0, Math.min(1, v)); }
    public void setSfxVolume(double v) { sfxVolume = Math.max(0, Math.min(1, v)); }
    public void close() { running = false; }

    // ------------------------------------------------------------------ on the mixer thread
    private void startSfx(Cue cue, Sample s, double gain, double pitch) {
        int count = 0;
        Voice oldest = null;
        for (Voice v : voices) if (v.bus == Bus.SFX) { count++; if (oldest == null) oldest = v; }
        if (count >= MAX_SFX && oldest != null) voices.remove(oldest);
        Voice v = new Voice();
        v.sample = s; v.bus = Bus.SFX; v.gain = v.target = gain; v.step = pitch; v.key = cue;
        voices.add(v);
    }

    private void changeLoop(Bus bus, Track track, Sample s, double fade) {
        Voice current = bus == Bus.MUSIC ? music : ambience;
        if (current != null && current.key == track) return;                     // already playing: nothing to do (never restarts)
        double perSample = 1.0 / Math.max(1, fade * RATE);
        if (current != null) {                                                    // fades out over the requested time, whatever its own fade-in was
            current.target = 0;
            current.ramp = current.gain * perSample + 1e-7;
            current.dying = true;
        }
        Voice next = null;
        if (track != null) {
            next = new Voice();
            next.sample = s; next.bus = bus; next.loop = true; next.key = track;
            next.gain = fade <= 0.001 ? track.gain : 0; next.target = track.gain; next.ramp = track.gain * perSample;
            voices.add(next);
        }
        if (bus == Bus.MUSIC) music = next; else ambience = next;
    }

    private void run() {
        short[] out = new short[CHUNK];
        byte[] bytes = new byte[CHUNK * 2];
        try {
            while (running) {
                render(out, CHUNK);
                for (int i = 0; i < CHUNK; i++) { bytes[2 * i] = (byte) out[i]; bytes[2 * i + 1] = (byte) (out[i] >> 8); }
                line.write(bytes, 0, bytes.length);
            }
        } catch (Throwable t) {
            report("audio thread stopped: " + t);
            available = false;
        } finally {
            try { line.stop(); line.flush(); line.close(); } catch (Throwable ignored) { }
        }
    }

    /** Mixes n samples. Public so a test can run the engine without a sound card. */
    public void render(short[] out, int n) {
        for (Runnable r; (r = requests.poll()) != null; ) r.run();
        double want = GameSettings.isSoundOn() ? 1 : 0;                               // the SOUND option in the menu
        double mk = 0.002 * n / 64.0;
        double[] mix = new double[n];
        for (Voice v : new ArrayList<>(voices)) {
            short[] pcm = v.sample.pcm;
            boolean done = false;
            for (int i = 0; i < n; i++) {
                if (v.gain != v.target) {
                    double d = v.target - v.gain;
                    v.gain += Math.abs(d) <= v.ramp ? d : Math.signum(d) * v.ramp;
                }
                int idx = (int) v.pos;
                if (idx >= pcm.length) {
                    if (v.loop) { v.pos -= pcm.length; idx = (int) v.pos; } else { done = true; break; }
                }
                double frac = v.pos - idx, a = pcm[idx], b = pcm[idx + 1 < pcm.length ? idx + 1 : (v.loop ? 0 : idx)];
                double s = (v.step == 1 ? a : a + (b - a) * frac) / 32768.0;
                double bus = v.bus == Bus.SFX ? sfxVolume : v.bus == Bus.MUSIC ? musicVolume * duck : musicVolume * Math.sqrt(duck);
                mix[i] += s * v.gain * bus;
                v.pos += v.step;
            }
            if (done || (v.dying && v.gain <= 0.0005)) voices.remove(v);
        }
        duck += (duckTarget - duck) * Math.min(1, 0.004 * n / 64.0 * 4);
        for (int i = 0; i < n; i++) {
            master += (want - master) * mk;
            double v = Math.tanh(mix[i] * master * 1.15) * 0.9;                       // a soft limiter: loud moments never crackle
            out[i] = (short) Math.round(v * 32767);
        }
        frames += n;
    }

    /** Number of sounds playing right now (self-test). */
    public int activeVoices() { return voices.size(); }
}

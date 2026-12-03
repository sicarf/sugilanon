package sugilanon.audio;

/**
 * THE ONE DOOR TO ALL SOUND (FACADE + SINGLETON). Game code only says WHAT happened ("the player jumped", "this area starts")
 * and never touches Java Sound. It also keeps the table that decides which music and air belong to which area.
 */
public final class GameAudio {
    /** Music of areas 0-5: training, forest, sunset, fireflies, torches (Tikbalang), Kapre battle. */
    private static final Track[] LEVEL_MUSIC = { Track.TRAINING, Track.FOREST_DAY, Track.SUNSET_FOREST, Track.FIREFLY_FOREST, Track.TORCH_FOREST, Track.KAPRE_BATTLE };
    /** The quiet air under the music: forest, forest, crystal cave, night graveyard, torch-lit lair, blood moon. */
    private static final Track[] LEVEL_AIR = { Track.DAY_AIR, Track.DAY_AIR, Track.CAVE_AIR, Track.NIGHT_AIR, Track.TORCH_AIR, Track.BLOOD_MOON_AIR };
    private static final double HEARING_RANGE = 230;           // game units: further away than this a creature is not heard

    /** Tests only: told about every sound request (a Cue, a Track, or the word SILENCE). */
    public static java.util.function.Consumer<Object> probe;

    private static AudioEngine engine;
    private static double listenerX, listenerY;
    private static boolean stepFlip;

    private GameAudio() { }

    /** Starts the mixer (once) and loads the sounds in the background. Safe to call again. */
    public static synchronized void init() {
        if (engine != null) return;
        engine = new AudioEngine(true);
        applyVolumes();
        if (engine.isAvailable()) {
            Thread loader = new Thread(engine::preload, "audio-loader");
            loader.setDaemon(true);
            loader.start();
        }
    }

    /** Pushes the music and effects volumes chosen in the options to the mixer. */
    public static void applyVolumes() {
        if (engine == null) return;
        engine.setMusicVolume(sugilanon.core.GameSettings.getMusicVolume());
        engine.setSfxVolume(sugilanon.core.GameSettings.getSfxVolume());
    }

    /** For tests and tools: use this engine instead of a real sound card. */
    public static synchronized void useEngine(AudioEngine e) { engine = e; }

    public static AudioEngine engine() { return engine; }

    // ------------------------------------------------------------------ effects
    public static void play(Cue cue) { play(cue, 1); }
    public static void play(Cue cue, double volume) {
        if (probe != null) probe.accept(cue);
        if (engine != null) engine.play(cue, volume);
    }

    /** The hero's position: sounds in the world get quieter the further they are from here. */
    public static void setListener(double x, double y) { listenerX = x; listenerY = y; }

    /** A sound that happens somewhere in the world. Volume falls smoothly with the distance. */
    public static void playAt(Cue cue, double x, double y) { playAt(cue, x, y, 1); }

    public static void playAt(Cue cue, double x, double y, double volume) {
        if (engine == null) return;
        double d = Math.hypot(x - listenerX, (y - listenerY) * 1.4);
        double near = 1 - d / HEARING_RANGE;
        if (near <= 0.04) return;
        if (probe != null) probe.accept(cue);
        engine.play(cue, volume * near * (0.35 + 0.65 * near));
    }

    /** Alternating footsteps (grass in the forest areas, stone in the cave, graveyard and lairs). */
    public static void footstep(boolean stone) {
        stepFlip = !stepFlip;
        play(stone ? (stepFlip ? Cue.STEP_STONE_1 : Cue.STEP_STONE_2) : (stepFlip ? Cue.STEP_GRASS_1 : Cue.STEP_GRASS_2));
    }

    // ------------------------------------------------------------------ music and air
    public static void music(Track t) { if (probe != null) probe.accept(t); if (engine != null) engine.music(t, 1.4); }
    public static void ambience(Track t) { if (probe != null) probe.accept(t); if (engine != null) engine.ambience(t, 1.8); }
    public static void silence() { if (probe != null) probe.accept("SILENCE"); if (engine != null) { engine.music(null, 0.8); engine.ambience(null, 0.8); } }
    public static void duck(double level) { if (engine != null) engine.duck(level); }

    /** The music and air that belong to an area (0-5). */
    public static void enterArea(int level) {
        int i = Math.max(0, Math.min(LEVEL_MUSIC.length - 1, level));
        music(LEVEL_MUSIC[i]);
        ambience(LEVEL_AIR[i]);
    }

    public static void enterTitle() { music(Track.TITLE); ambience(Track.NIGHT_AIR); }
    public static void enterHomecoming() { music(Track.HOMECOMING); ambience(null); }
    public static boolean isStoneArea(int level) { return level >= 2; }
}

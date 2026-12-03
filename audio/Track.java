package sugilanon.audio;

/** The music loops and the quiet "air" loops that play under them. Loops are seamless, so they simply wrap around. */
public enum Track {
    // ---- music (pack, gain 0.45 as suggested by its manifest)
    TITLE("music/title_balete_loop", 0.45, true), TRAINING("music/training_clearing_loop", 0.45, true),
    FOREST_DAY("music/forest_day_loop", 0.45, true), SUNSET_FOREST("music/sunset_forest_loop", 0.45, true),
    FIREFLY_FOREST("music/firefly_forest_loop", 0.45, true), TORCH_FOREST("music/torch_forest_loop", 0.45, true),
    KAPRE_BATTLE("music/kapre_battle_loop", 0.45, true), HOMECOMING("music/homecoming_loop", 0.45, true),
    // ---- ambience (pack gain 0.3; the cave and blood-moon loops were made for this game)
    DAY_AIR("ambience/day_forest_loop", 0.3, false), NIGHT_AIR("ambience/night_forest_loop", 0.3, false), TORCH_AIR("ambience/torch_loop", 0.3, false),
    CAVE_AIR("ambience/cave_loop", 0.3, false), BLOOD_MOON_AIR("ambience/blood_moon_loop", 0.3, false);

    final String file;
    final double gain;
    final boolean music;

    Track(String file, double gain, boolean music) { this.file = file; this.gain = gain; this.music = music; }
}

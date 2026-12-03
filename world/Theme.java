package sugilanon.world;

import sugilanon.enemy.*;

import java.awt.Color;

/**
 * The mood of one area: how dark it is, the colour of the shadows, and so on.
 * Areas 0-2 are bright and enchanted, 3 is a firefly dusk, 4 is dark, 5 is a blood-red night of fire.
 */
public final class Theme {
    public static final int COUNT = 8;
    /** Which look each level uses (level 4 is the Tikbalang arena, theme 6). Theme 4 (graveyard) is kept as a spare look. */
    private static final int[] LEVEL_THEME = { 0, 1, 7, 4, 6, 5 };

    private final int index;
    private final String mood;
    private final int darkness, vignette;
    private final Color tint;
    private final double glowStrength;

    private Theme(int index, String mood, int darkness, int vignette, Color tint, double glowStrength) {
        this.index = index;
        this.mood = mood;
        this.darkness = darkness;
        this.vignette = vignette;
        this.tint = tint;
        this.glowStrength = glowStrength;
    }

    private static final Theme[] ALL = {
        new Theme(0, "Enchanted meadow",   0,  30, new Color(70, 50, 20), 0.35),
        new Theme(1, "Golden forest dusk", 8, 70, new Color(40, 26, 8), 0.65),
        new Theme(2, "Crystal garden",    12,  75, new Color(60, 24, 80), 0.55),
        new Theme(3, "Firefly dusk",      66, 115, new Color(40, 14, 40), 0.85),
        new Theme(4, "Haunted graveyard", 104, 160, new Color(4, 12, 22), 1.00),
        new Theme(5, "Blood moon fires",  96, 160, new Color(44, 2, 4),  1.00),
        new Theme(6, "Tikbalang lair",    84, 150, new Color(36, 6, 8),  1.00),
        new Theme(7, "Crystal cave",      52, 110, new Color(6, 16, 36), 1.00)
    };

    public static Theme forLevel(int level) { return ALL[LEVEL_THEME[Math.max(0, Math.min(level, LEVEL_THEME.length - 1))]]; }

    /** How big Bokbok's own light is (the graveyard is so dark that his light is smaller). */
    public double getLightScale() { return index == 4 ? 0.7 : index == 7 ? 0.9 : 1.0; }

    public int getIndex() { return index; }
    public String getMood() { return mood; }
    /** How dark the area is (0 = full daylight, 255 = black). */
    public int getDarkness() { return darkness; }
    /** How dark the corners of the screen are. */
    public int getVignette() { return vignette; }
    public Color getTint() { return tint; }
    /** How strongly monster glows and magic show (they are subtle in daylight). */
    public double getGlowStrength() { return glowStrength; }
}

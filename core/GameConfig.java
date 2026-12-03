package sugilanon.core;

import sugilanon.enemy.*;

/**
 * ONE PLACE FOR EVERY NUMBER YOU MAY WANT TO TWEAK.
 * Change a value, save, run again. No other file needs to be touched.
 */
public final class GameConfig {
    private GameConfig() { }

    // ===================== MAIN MENU =====================
    /** Small text in the top-right corner of the main menu. */
    public static final String VERSION_LABEL = "DEMO V1.0";
    /** The lines shown on the CREDITS screen (capitals look best). Change them to your own names! */
    public static final String[] CREDITS = {
        "SUGILANON", "MYTHICAL FILIPINO CREATURES", "",
        "DESIGN", "KARLO ROSLINDA", "",
        "CODE", "FRANCIS BALINTONGOG", "",
        "DOCUMENTATION", "APRIL MEDALLA", "",
        "KAIRO TEAM", "MADE WITH JAVA AND STRESS", "",
        "THANK YOU FOR PLAYING!"
    };

    // ===================== SCREEN =====================
    /** Window size as a percent of the full 1280x720 picture. 100 = 1280x720, 75 = 960x540 (for small screens). */
    public static final int WINDOW_PERCENT = 100;

    /** true = dynamic lighting and dark corners (prettier). false = faster on old computers. */
    public static final boolean LIGHTING = true;

    // ===================== TESTING =====================
    /** Which level the game starts at (0 = tutorial, 4 = Tikbalang boss arena, 5 = Kapre). Handy to test one level fast. */
    public static final int START_LEVEL = 0;
    /** true = Bokbok cannot be hurt. Use only for testing! */
    public static final boolean GOD_MODE = false;

    // ===================== DIFFICULTY =====================
    /** 1.0 = normal, 0.5 = easy (half HP), 2.0 = hard (double HP). */
    public static final double ENEMY_HP_MULTIPLIER = 1.0;
    /** Extra damage every enemy touch deals (0 = normal, 1 = hard). */
    public static final int ENEMY_TOUCH_BONUS = 0;
    /** 1.0 = normal. 2.0 = level up twice as fast. */
    public static final double XP_MULTIPLIER = 1.0;
    /** Chance (0.0 - 1.0) that an enemy drops a potion. */
    public static final double HP_DROP_CHANCE = 0.22;
    public static final double MANA_DROP_CHANCE = 0.25;

    /** How much bigger the normal enemies are drawn AND how big their hit-boxes are (1.0 = the old size). */
    public static final double ENEMY_SCALE = 1.4;

    // ===================== BOKBOK =====================
    public static final int PLAYER_MAX_HP = 5;
    public static final int PLAYER_MAX_MANA = 50;
    public static final double PLAYER_SPEED = 1.5;
    /** Jump power. 5.0 = about 3 tiles high. */
    public static final double PLAYER_JUMP = 5.0;
    /** Frames of invulnerability after being hurt (60 = 1 second). */
    public static final int HURT_INVULN_FRAMES = 60;
    /** Mana regained every frame by itself (0.02 = about 1.2 per second). */
    public static final double MANA_REGEN = 0.02;
    /** Mana regained for every melee hit. */
    public static final int MANA_ON_HIT = 5;

    // ===================== POTIONS =====================
    public static final int MAX_POTIONS = 5;
    public static final int HP_POTION_HEAL = 2;
    public static final int MANA_POTION_RESTORE = 30;
}

package sugilanon.core;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;

/** Choices the player makes in the menus. The options are remembered between runs in ~/.sugilanon/settings.properties. */
public final class GameSettings {
    private static final File FILE = new File(System.getProperty("user.home"), ".sugilanon" + File.separator + "settings.properties");
    private static Gender gender = Gender.BOY;
    private static boolean soundOn = true, lightingOn = GameConfig.LIGHTING, shakeOn = true;
    private static double musicVolume = 1.0, sfxVolume = 1.0;

    static { load(); }

    private GameSettings() { }

    public static Gender getGender() { return gender; }
    public static void setGender(Gender g) { if (g != null) gender = g; }

    public static boolean isSoundOn() { return soundOn; }
    public static void setSoundOn(boolean on) { soundOn = on; save(); }

    public static boolean isLightingOn() { return lightingOn; }
    public static void setLightingOn(boolean on) { lightingOn = on; save(); }

    /** Screen shake on hits and smashes (some players prefer a calm picture). */
    public static boolean isShakeOn() { return shakeOn; }
    public static void setShakeOn(boolean on) { shakeOn = on; save(); }

    public static double getMusicVolume() { return musicVolume; }
    public static void setMusicVolume(double v) { musicVolume = Math.max(0, Math.min(1, v)); save(); }
    public static double getSfxVolume() { return sfxVolume; }
    public static void setSfxVolume(double v) { sfxVolume = Math.max(0, Math.min(1, v)); save(); }

    private static void load() {
        if (!FILE.exists()) return;
        try (InputStream in = new FileInputStream(FILE)) {
            Properties p = new Properties();
            p.load(in);
            soundOn = Boolean.parseBoolean(p.getProperty("sound", "true"));
            lightingOn = Boolean.parseBoolean(p.getProperty("lighting", String.valueOf(GameConfig.LIGHTING)));
            shakeOn = Boolean.parseBoolean(p.getProperty("shake", "true"));
            musicVolume = Math.max(0, Math.min(1, Double.parseDouble(p.getProperty("music", "1.0"))));
            sfxVolume = Math.max(0, Math.min(1, Double.parseDouble(p.getProperty("sfx", "1.0"))));
        } catch (Exception e) { /* a broken file just means the defaults */ }
    }

    private static void save() {
        try {
            FILE.getParentFile().mkdirs();
            Properties p = new Properties();
            p.setProperty("sound", String.valueOf(soundOn));
            p.setProperty("lighting", String.valueOf(lightingOn));
            p.setProperty("shake", String.valueOf(shakeOn));
            p.setProperty("music", String.format(java.util.Locale.ROOT, "%.2f", musicVolume));
            p.setProperty("sfx", String.format(java.util.Locale.ROOT, "%.2f", sfxVolume));
            try (OutputStream out = new FileOutputStream(FILE)) { p.store(out, "SUGILANON options"); }
        } catch (Exception e) { /* not being able to remember is not a reason to stop the game */ }
    }
}

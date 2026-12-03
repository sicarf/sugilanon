package sugilanon.core;

import sugilanon.player.*;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.Properties;

/**
 * The saved game: which area Bokbok (or Apol) reached and everything he carries.
 * Stored as a small text file in  <your home folder>/.sugilanon/save.properties  - you can delete it to start fresh.
 */
public final class SaveGame {
    private static final File FILE = new File(System.getProperty("user.home"), ".sugilanon" + File.separator + "save.properties");

    private SaveGame() { }

    public static boolean exists() { return FILE.isFile(); }

    /** Writes the save. Returns false if the file could not be written (the game just carries on). */
    public static boolean save(int area, Gender gender, Player p) {
        Properties pr = new Properties();
        pr.setProperty("area", String.valueOf(area));
        pr.setProperty("gender", gender.name());
        pr.setProperty("xp", String.valueOf(p.getXp()));
        pr.setProperty("maxHp", String.valueOf(p.getMaxHealth()));
        pr.setProperty("hp", String.valueOf(p.getMaxHealth()));              // a new area starts with full hearts
        pr.setProperty("maxMana", String.valueOf(p.getMaxMana()));
        pr.setProperty("hpPotions", String.valueOf(p.getHpPotions()));
        pr.setProperty("manaPotions", String.valueOf(p.getManaPotions()));
        pr.setProperty("power", String.valueOf(p.getPowerBonus()));
        Weapon sword = p.getInventory().get(DamageType.SWORD);
        pr.setProperty("panday", String.valueOf(sword instanceof PandaySword));
        Weapon hw = p.getInventory().get(DamageType.HOLY_WATER), gl = p.getInventory().get(DamageType.GARLIC);
        pr.setProperty("holyWater", String.valueOf(hw == null ? -1 : hw.getAmmo()));
        pr.setProperty("garlic", String.valueOf(gl == null ? -1 : gl.getAmmo()));
        try {
            FILE.getParentFile().mkdirs();
            try (OutputStream out = Files.newOutputStream(FILE.toPath())) { pr.store(out, "Sugilanon save"); }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static Properties read() {
        Properties pr = new Properties();
        try (InputStream in = Files.newInputStream(FILE.toPath())) { pr.load(in); } catch (Exception e) { return null; }
        return pr;
    }

    private static int num(Properties p, String key, int def) {
        try { return Integer.parseInt(p.getProperty(key, String.valueOf(def)).trim()); } catch (NumberFormatException e) { return def; }
    }

    /** The area the save will continue in, or -1 if there is no usable save. */
    public static int savedArea() {
        Properties p = exists() ? read() : null;
        return p == null ? -1 : Math.max(0, Math.min(num(p, "area", 0), 99));
    }

    /** Short text for the menu, like "AREA 3 - LV 5". */
    public static String describe() {
        Properties p = exists() ? read() : null;
        if (p == null) return "";
        Gender g = Gender.BOY;
        try { g = Gender.valueOf(p.getProperty("gender", "BOY")); } catch (IllegalArgumentException e) { /* keep default */ }
        return g.getLabel().toUpperCase() + "  AREA " + num(p, "area", 0) + "  LV " + XpTable.levelFor(num(p, "xp", 0));
    }

    /** Puts the saved items and stats on the player and returns the hero that was saved (null if there is no save). */
    public static Gender load(Player player) {
        Properties p = exists() ? read() : null;
        if (p == null) return null;
        Gender g = Gender.BOY;
        try { g = Gender.valueOf(p.getProperty("gender", "BOY")); } catch (IllegalArgumentException e) { /* keep default */ }
        player.restoreProgress(num(p, "xp", 0), num(p, "maxHp", GameConfig.PLAYER_MAX_HP), num(p, "hp", GameConfig.PLAYER_MAX_HP),
                num(p, "maxMana", GameConfig.PLAYER_MAX_MANA), num(p, "hpPotions", 0), num(p, "manaPotions", 0), num(p, "power", 0),
                Boolean.parseBoolean(p.getProperty("panday", "false")), num(p, "holyWater", -1), num(p, "garlic", -1));
        return g;
    }
}

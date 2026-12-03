package sugilanon.art;

import sugilanon.core.*;
import sugilanon.enemy.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * One place that builds and remembers every picture in the game.
 * Ask for what you need, for example  SpriteBank.aswang()  or  SpriteBank.player(Gender.GIRL, 3).
 * Pictures are built the first time they are needed and then reused.
 */
public final class SpriteBank {
    private static final Map<String, Sprite> CACHE = new HashMap<>();

    private SpriteBank() { }

    /** Splits a PNG strip (frames side by side) into frames. If anything goes wrong a visible placeholder is used. */
    private static synchronized Sprite strip(String key, String[] chunks, int frames) {
        Sprite s = CACHE.get(key);
        if (s != null) return s;
        BufferedImage[] imgs = new BufferedImage[frames];
        try {
            StringBuilder sb = new StringBuilder();
            for (String c : chunks) sb.append(c);
            BufferedImage sheet = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(sb.toString())));
            int fw = sheet.getWidth() / frames;
            for (int i = 0; i < frames; i++) {
                imgs[i] = new BufferedImage(fw, sheet.getHeight(), BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = imgs[i].createGraphics();
                g.drawImage(sheet, -i * fw, 0, null);
                g.dispose();
            }
        } catch (Exception e) {
            for (int i = 0; i < frames; i++) {
                imgs[i] = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = imgs[i].createGraphics();
                g.setColor(Color.MAGENTA);
                g.fillRect(0, 0, 32, 32);
                g.dispose();
            }
        }
        s = new Sprite(imgs);
        CACHE.put(key, s);
        return s;
    }

    /** Cuts a 4x4 sheet of 64x64 frames (16 frames, row by row) into a Sprite. */
    private static Sprite sheet(String key, String[] chunks, boolean doubleSize) { return sheet(key, chunks, doubleSize ? 2 : 1); }

    /** factor = how many times bigger (1, 2 or 3) - bigger ones are smoothed with Scale2x / Scale3x so they stay sharp. */
    private static synchronized Sprite sheet(String key, String[] chunks, int factor) {
        Sprite s = CACHE.get(key);
        if (s != null) return s;
        BufferedImage[] imgs = new BufferedImage[16];
        try {
            StringBuilder sb = new StringBuilder();
            for (String c : chunks) sb.append(c);
            BufferedImage sheet = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(sb.toString())));
            for (int i = 0; i < 16; i++) {
                BufferedImage cell = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = cell.createGraphics();
                g.drawImage(sheet, -(i % 4) * 64, -(i / 4) * 64, null);
                g.dispose();
                imgs[i] = factor == 3 ? PixelArt.scale3x(cell) : factor == 2 ? PixelArt.scale2x(cell) : cell;
            }
        } catch (Exception e) {
            for (int i = 0; i < 16; i++) {
                imgs[i] = new BufferedImage(64 * factor, 64 * factor, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = imgs[i].createGraphics();
                g.setColor(Color.MAGENTA);
                g.fillRect(0, 0, imgs[i].getWidth(), imgs[i].getHeight());
                g.dispose();
            }
        }
        s = new Sprite(imgs);
        CACHE.put(key, s);
        return s;
    }

    // ------------------------------------------------------------ the hero (hand-made HeroSheet, or painted by HeroArt as a back-up)
    /** The sheet layout of this hero, or null when the old painted hero is being used. */
    public static HeroSheet heroSheet(Gender gender) {
        HeroSheet h = gender == Gender.GIRL ? HeroSheet.APOL : HeroSheet.BOKBOK;
        return h.getSprite() != null ? h : null;
    }

    /** Frames: 0-1 idle, 2-5 walk, 6 jump, 7 fall. tier = outfit (0-5, grows with the level). */
    public static synchronized Sprite player(Gender gender, int tier) {
        boolean girl = gender == Gender.GIRL;
        int t = Math.max(0, Math.min(5, tier));
        Sprite hand = (girl ? HeroSheet.APOL : HeroSheet.BOKBOK).getSprite();   // the hand-made sheet (same picture at every level)
        if (hand != null) return hand;                                             // if the sheet is missing we fall back to the painted hero below
        String key = (girl ? "girl" : "boy") + t;
        Sprite s = CACHE.get(key);
        if (s == null) {
            BufferedImage[] imgs = new BufferedImage[HeroArt.FRAMES];
            for (int f = 0; f < imgs.length; f++) imgs[f] = HeroArt.draw(girl, t, f).toImage();
            s = new Sprite(imgs);
            CACHE.put(key, s);
        }
        return s;
    }

    // ------------------------------------------------------------ creatures
    /** The monster picture made scarier (darker, more contrast, tinted with its own colour). Cached. */
    private static synchronized Sprite dread(String key, Sprite base, int tint, double amount) {
        String k = key + "_dread";
        Sprite s = CACHE.get(k);
        if (s == null) { s = base.transformed(b -> PixelArt.dread(b, tint, amount)); CACHE.put(k, s); }
        return s;
    }

    private static Sprite dreadStrip(String key, String[] chunks, int frames, int tint, double amount) { return dread(key, strip(key, chunks, frames), tint, amount); }

    public static Sprite aswang     () { return dread("aswang", sheet("aswang", MonsterArt.ASWANG, false), 0xB01018, 0.22); }
    public static Sprite ghost      () { return dread("ghost", sheet("ghost", MonsterArt.GHOST, false), 0x5070C8, 0.22); }
    public static Sprite manananggal() { return dread("manananggal", sheet("manananggal", MonsterArt.MANANANGGAL, false), 0x8A20B8, 0.22); }
    public static Sprite tikbalang  () { return dread("tikbalang", sheet("tikbalang", MonsterArt.TIKBALANG, false), 0xB02010, 0.22); }
    /** Boss version of the Tikbalang: drawn twice as big. */
    public static synchronized Sprite tikbalangBoss() {
        Sprite s = CACHE.get("tikbalangBoss");
        if (s == null) { s = sheet("tikbalangBossBase", MonsterArt.TIKBALANG, 3).transformed(PixelArt::menace); CACHE.put("tikbalangBoss", s); }
        return s;
    }
    /** Red copy of the boss, drawn slightly offset behind it to make a burning outline. */
    public static synchronized Sprite tikbalangBossAura() {
        Sprite s = CACHE.get("tikbalangBossAura");
        if (s == null) { s = sheet("tikbalangBossBase", MonsterArt.TIKBALANG, 3).transformed(b -> PixelArt.silhouette(b, 0xFF3A18)); CACHE.put("tikbalangBossAura", s); }
        return s;
    }
    public static Sprite tiktik     () { return dread("tiktik", sheet("tiktik", MonsterArt.TIKTIK, false), 0x58A028, 0.22); }
    /** The final boss is drawn three times as big (smoothed with Scale3x so it stays sharp), darker and scarier. */
    public static Sprite kapre()       { return dread("kapre", sheet("kapreBase", MonsterArt.KAPRE, 3), 0x4A1810, 0.34); }
    public static Sprite boar()        { return dreadStrip("boar", CreatureArt.BOAR, CreatureArt.BOAR_FRAMES, 0x901010, 0.18); }
    public static Sprite dummy()       { return strip("dummy", CreatureArt.DUMMY, CreatureArt.DUMMY_FRAMES); }

    // ------------------------------------------------------------ npc, items, projectiles
    public static Sprite dwende()      { return strip("dwende", CreatureArt.DWENDE, CreatureArt.DWENDE_FRAMES); }
    public static Sprite hpPotion()    { return strip("potionHp", CreatureArt.POTION_HP, CreatureArt.POTION_HP_FRAMES); }
    public static Sprite manaPotion()  { return strip("potionMp", CreatureArt.POTION_MP, CreatureArt.POTION_MP_FRAMES); }
    public static Sprite xpOrb()       { return strip("xpOrb", CreatureArt.XP_ORB, CreatureArt.XP_ORB_FRAMES); }
    public static Sprite holyWater()   { return strip("holyWater", CreatureArt.HOLY_WATER, CreatureArt.HOLY_WATER_FRAMES); }
    public static Sprite garlic()      { return strip("garlic", CreatureArt.GARLIC, CreatureArt.GARLIC_FRAMES); }
    public static Sprite slashWave()   { return strip("wave", CreatureArt.WAVE, CreatureArt.WAVE_FRAMES); }

    /** Red-only version of a picture (the main menu uses it). */
    public static synchronized Sprite redTint(String name, Sprite s) {
        String key = "red_" + name;
        Sprite r = CACHE.get(key);
        if (r == null) {
            r = s.transformed(PixelArt::redTint);
            CACHE.put(key, r);
        }
        return r;
    }
}

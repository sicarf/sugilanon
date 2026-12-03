package sugilanon.core;

import sugilanon.enemy.*;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/**
 * LIBRO NI LOLA: the grandmother's book of creatures. A creature is added the first time Bokbok SEES it.
 * What was discovered is remembered between games (file: <home folder>/.sugilanon/libro.properties).
 */
public final class Bestiary {
    /** One page of the book. */
    public static final class Entry {
        public final String id, name, kind, weakness, found, lore, sheet;
        Entry(String id, String name, String kind, String weakness, String found, String lore, String sheet) {
            this.id = id; this.name = name; this.kind = kind; this.weakness = weakness; this.found = found; this.lore = lore; this.sheet = sheet;
        }
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final Set<String> FOUND = new HashSet<>();
    private static final File FILE = new File(System.getProperty("user.home"), ".sugilanon" + File.separator + "libro.properties");
    private static boolean loaded;
    private static String lastNew;

    static {
        add("duwende", "DUWENDE", "EARTH SPIRIT", "NONE - BE KIND", "EVERY AREA", "LITTLE FOLK OF THE MOUNDS. RESPECT THEM AND THEY GIVE GIFTS. ANGER THEM AND THEY VANISH.", "Duwende");
        add("aswang", "ASWANG", "SHAPE-SHIFTER", "GARLIC", "AREAS 1 - 3", "BY DAY A NEIGHBOR, BY NIGHT A HUNGRY GHOUL WITH LONG CLAWS. GARLIC MAKES IT FLEE.", "Aswang");
        add("tiktik", "TIKTIK", "NIGHT STALKER", "GARLIC, HOLY WATER", "AREAS 2 - 3", "ITS CLICKING TIK-TIK-TIK GROWS LOUDER WHEN IT IS FAR AND SOFTER WHEN IT IS NEAR. DO NOT TRUST YOUR EARS.", "Tiktik");
        add("manananggal", "MANANANGGAL", "WINGED HORROR", "GARLIC", "AREAS 2 - 5", "AT NIGHT SHE SPLITS IN TWO AND FLIES OFF WITH BAT WINGS. SALT AND GARLIC ON HER BODY ENDS HER.", "Manananggal");
        add("multo", "MULTO", "RESTLESS GHOST", "HOLY WATER", "AREAS 0 - 3", "A SPIRIT THAT CANNOT REST. IT DRIFTS THROUGH WALLS AND SCREAMS. HOLY WATER BURNS IT AWAY.", "Multo");
        add("baboy_ramo", "BABOY RAMO", "WILD BOAR", "THE PANDAY'S SWORD", "AREAS 1 - 3", "A BOAR WITH MOSS ON ITS BACK AND FIRE IN ITS EYES. IT CHARGES IN A STRAIGHT LINE. SIDESTEP OR DASH.", "WildBoar");
        add("tikbalang", "TIKBALANG", "HORSE TRICKSTER", "THE PANDAY'S SWORD", "AREA 3", "TALL AS A MAN WITH A HORSE'S HEAD. IT LEADS TRAVELERS IN CIRCLES THROUGH THE FOREST. FAST, SO DASH.", "Tikbalang");
        add("tikbalang_lord", "TIKBALANG LORD", "GUARDIAN OF THE LAIR", "THE PANDAY'S SWORD", "AREA 4", "THE KING OF ALL TIKBALANG. KICKS WHO STAND CLOSE, FLINGS WAVES OF EARTH AND TURNS THE WORLD UPSIDE DOWN.", "TikbalangBlack");
        add("kapre", "KAPRE", "GIANT TREE SPIRIT", "THE PANDAY'S SWORD", "AREA 5", "A HUGE SPIRIT OF THE BALETE TREE WHO SMOKES A BIG CIGAR. HIS SMOKE BLINDS. HIS FISTS SHAKE THE EARTH.", "Kapre");
    }

    private Bestiary() { }

    private static void add(String id, String name, String kind, String weak, String found, String lore, String sheet) {
        ENTRIES.add(new Entry(id, name, kind, weak, found, lore, sheet));
    }

    public static List<Entry> entries() { return Collections.unmodifiableList(ENTRIES); }
    public static int total() { return ENTRIES.size(); }

    public static synchronized int count() {
        load();
        return FOUND.size();
    }

    public static synchronized boolean isDiscovered(String id) {
        load();
        return FOUND.contains(id);
    }

    /** Which page a monster belongs to (null for things that are not in the book, like training dummies). */
    public static String idFor(Enemy e) {
        switch (e.getClass().getSimpleName()) {
            case "Aswang":       return "aswang";
            case "Tiktik":       return "tiktik";
            case "Manananggal":  return "manananggal";
            case "Ghost":        return "multo";
            case "BaboyRamo":    return "baboy_ramo";
            case "Tikbalang":    return "tikbalang";
            case "TikbalangBoss": return "tikbalang_lord";
            case "Kapre":        return "kapre";
            default:             return null;
        }
    }

    /** Adds a page the first time a creature is seen. Returns true if it was new. */
    public static synchronized boolean discover(String id) {
        if (id == null) return false;
        load();
        if (!FOUND.add(id)) return false;
        for (Entry e : ENTRIES) if (e.id.equals(id)) { lastNew = e.name; EventBus.get().publish(EventBus.GameEvent.ENEMY_DISCOVERED, e.name); }
        save();
        return true;
    }

    /** The name of the creature found since the last call (for the on-screen "new page" message), or null. */
    public static synchronized String takeNewName() {
        String n = lastNew;
        lastNew = null;
        return n;
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE.toPath())) {
            p.load(in);
            for (String s : p.getProperty("found", "").split(",")) if (!s.trim().isEmpty()) FOUND.add(s.trim());
        } catch (Exception e) { /* no book yet */ }
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("found", String.join(",", FOUND));
        try {
            FILE.getParentFile().mkdirs();
            try (OutputStream out = Files.newOutputStream(FILE.toPath())) { p.store(out, "Libro ni Lola"); }
        } catch (Exception e) { /* the book just won't be remembered */ }
    }
}

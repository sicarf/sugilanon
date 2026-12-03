package sugilanon.art;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import javax.imageio.ImageIO;

/**
 * A creature's sprite sheet (64x64 cells, 8 per row) plus its animation clips (idle, walk/fly/float, attack, hurt, death).
 * The sheets live in  art/creatures/<Name>Sheet.png  and their clip tables in  art/creatures/<Name>.properties
 * (made by {@link CreatureBaker}: the pack's pictures, darkened, with glowing red eyes).
 *
 * Clips know their frame times, so animations are smooth and always the same speed.
 */
public final class CreatureSheet {
    /** One animation: frames start..start+count-1, each shown for its own number of milliseconds. */
    public static final class Clip {
        public final int start, count, hitFrame;
        public final boolean loop;
        private final int[] ms;
        private final int total;

        Clip(int start, int[] ms, boolean loop, int hitFrame) {
            this.start = start; this.count = ms.length; this.ms = ms; this.loop = loop; this.hitFrame = hitFrame;
            int t = 0;
            for (int m : ms) t += m;
            this.total = t;
        }

        public int getTotalMs() { return total; }

        /** Sheet frame number to show after this many milliseconds (loops, or holds the last picture). */
        public int frameAtMs(long elapsed) {
            long t = Math.max(0, elapsed);
            if (loop) t %= total; else if (t >= total) return start + count - 1;
            for (int i = 0; i < count; i++) { if (t < ms[i]) return start + i; t -= ms[i]; }
            return start + count - 1;
        }

        /** The same, for game frames (60 per second). */
        public int frameAt(int ticks) { return frameAtMs(Math.round(ticks * 1000f / 60f)); }

        /** True on the one game frame where the art "makes contact" (claws land, rock leaves the hand ...). */
        public boolean isHitTick(int ticks) {
            if (hitFrame < 0) return false;
            int hitMs = 0;
            for (int i = 0; i < hitFrame && i < count; i++) hitMs += ms[i];
            int hitTick = Math.round(hitMs * 60f / 1000f);
            return ticks == hitTick;
        }

        /** Frame numbers of the whole clip (for corpses that play a death animation). */
        public int[] frames() {
            int[] f = new int[count];
            for (int i = 0; i < count; i++) f[i] = start + i;
            return f;
        }
    }

    private static final Map<String, CreatureSheet> CACHE = new HashMap<>();

    private final Sprite sprite;
    private final Map<String, Clip> clips = new HashMap<>();
    private final Map<String, String> aliases = new HashMap<>();
    private final boolean centered;
    private final int feetRow;                     // in picture pixels of the (possibly enlarged) cell
    private final int cellSize;

    private CreatureSheet(Sprite sprite, Properties p) {
        this.sprite = sprite;
        this.centered = "center".equals(p.getProperty("anchor.space", "feet"));
        for (String action : p.getProperty("animations", "").split(",")) {
            action = action.trim();
            if (action.isEmpty()) continue;
            String[] d = p.getProperty(action + ".durationMs", "100").split(",");
            int[] ms = new int[d.length];
            for (int i = 0; i < d.length; i++) ms[i] = Integer.parseInt(d[i].trim());
            clips.put(action, new Clip(Integer.parseInt(p.getProperty(action + ".startIndex", "0")), ms,
                    Boolean.parseBoolean(p.getProperty(action + ".loop", "true")), Integer.parseInt(p.getProperty(action + ".hitFrame", "-1"))));
        }
        for (String k : p.stringPropertyNames()) if (k.startsWith("alias.")) aliases.put(k.substring(6), p.getProperty(k));
        this.cellSize = sprite.getHeight();
        this.feetRow = measureFeet(sprite);
    }

    /** Where the creature's feet are in the picture (median bottom of the first frames). */
    private static int measureFeet(Sprite s) {
        int[] bottoms = new int[Math.min(8, s.getFrameCount())];
        for (int f = 0; f < bottoms.length; f++) {
            BufferedImage img = s.getFrame(f);
            int b = 0;
            for (int y = img.getHeight() - 1; y >= 0 && b == 0; y--)
                for (int x = 0; x < img.getWidth(); x++) if ((img.getRGB(x, y) >>> 24) > 60) { b = y + 1; break; }
            bottoms[f] = b;
        }
        java.util.Arrays.sort(bottoms);
        return bottoms[bottoms.length / 2];
    }

    /** Loads (once) the sheet called name, for example "Aswang". Returns null if the files are missing. */
    public static CreatureSheet get(String name) { return get(name, 1); }

    /** The same sheet made 2 or 3 times bigger and smoothed (Scale2x / Scale3x) - used for the giant bosses. */
    public static synchronized CreatureSheet get(String name, int factor) {
        String key = name + "@" + factor;
        if (CACHE.containsKey(key)) return CACHE.get(key);
        CreatureSheet cs = null;
        try (InputStream png = CreatureSheet.class.getResourceAsStream("/sugilanon/art/creatures/" + name + "Sheet.png");
             InputStream props = CreatureSheet.class.getResourceAsStream("/sugilanon/art/creatures/" + name + ".properties")) {
            if (png != null && props != null) {
                BufferedImage sheet = ImageIO.read(png);
                Properties p = new Properties();
                p.load(props);
                int cols = Integer.parseInt(p.getProperty("sheet.columns", "8"));
                int frames = Integer.parseInt(p.getProperty("frames", String.valueOf(cols * (sheet.getHeight() / 64))));
                BufferedImage[] out = new BufferedImage[frames];
                for (int i = 0; i < frames; i++) {
                    BufferedImage cell = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = cell.createGraphics();
                    g.drawImage(sheet, -(i % cols) * 64, -(i / cols) * 64, null);
                    g.dispose();
                    out[i] = factor == 3 ? PixelArt.scale3x(cell) : factor == 2 ? PixelArt.scale2x(cell) : cell;
                }
                cs = new CreatureSheet(new Sprite(out), p);
            }
        } catch (Exception e) {
            cs = null;
        }
        CACHE.put(key, cs);
        return cs;
    }

    public Sprite getSprite() { return sprite; }
    /** The clip called action (an alias such as "walk" for "fly" works too). Never null for a known action. */
    public Clip clip(String action) {
        Clip c = clips.get(action);
        if (c == null && aliases.containsKey(action)) c = clips.get(aliases.get(action));
        return c;
    }
    /** true = flying/floating creature (its picture is centred on the body), false = walks on its feet. */
    public boolean isCentered() { return centered; }
    /** Row of the 64x64 picture where the feet touch the floor. */
    public int getFeetRow() { return feetRow; }
    /** Empty space under the feet, in game units (so the feet can be put exactly on the floor). */
    public double getFootPadUnits() { return (cellSize - feetRow) / (double) Sprite.PX; }
}

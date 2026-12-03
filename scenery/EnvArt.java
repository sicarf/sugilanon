package sugilanon.scenery;

import sugilanon.world.Level;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * THE ART OF EVERY AREA, from art packs that all share one format (see docs/ENVIRONMENT_ART.md):
 * 64 x 64 tiles and props with hard alpha, three 1024 x 576 backgrounds (far = sky, mid = middle layer, near = foreground leaves),
 * one large landmark and a 4-frame drifting-particle effect. A 64-pixel tile is exactly one game tile (16 units at 4 pixels per unit), so
 * the terrain is copied pixel for pixel. The pictures are painted ONCE when the area loads; only the particles animate.
 * Packs: forest (tutorial), sunset, cave, graveyard, lair (Tikbalang) and red (the final area).
 */
public final class EnvArt {
    private static final String ROOT = "/sugilanon/scenery/env/";
    private static final String[] PACK_OF_LEVEL = { "forest", "sunset", "cave", "graveyard", "lair", "red" };
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    private static final Map<String, List<String[]>> PROPS = new HashMap<>();
    private static final double BG_SCALE = 1.25;                      // 1024 x 576 painting -> exactly the 1280 x 720 pixels of the game view

    private EnvArt() { }

    public static String packFor(int level) { return PACK_OF_LEVEL[Math.max(0, Math.min(level, PACK_OF_LEVEL.length - 1))]; }

    public static synchronized BufferedImage img(String path) {
        if (CACHE.containsKey(path)) return CACHE.get(path);
        BufferedImage im = null;
        try (InputStream in = EnvArt.class.getResourceAsStream(ROOT + path)) {
            if (in != null) im = ImageIO.read(in);
        } catch (Exception e) { im = null; }
        CACHE.put(path, im);
        return im;
    }

    /** True if this pack is in the project (otherwise the old painted scenery is used). */
    public static boolean available(String pack) { return img(pack + "/tiles/grass_top_a.png") != null && img(pack + "/bg/far.png") != null; }

    private static int hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h ^= h >>> 13; h *= 0x5bd1e995;
        return (h ^ (h >>> 15)) & 0x7fffffff;
    }

    static void nearest(Graphics2D g) { g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR); }

    // ------------------------------------------------------------------ the backgrounds (endless: normal and mirrored copies side by side)
    /** A background scaled to the view and doubled with its mirror image, so it can scroll forever without a seam. */
    public static BufferedImage strip(String pack, String layer) {
        BufferedImage src = img(pack + "/bg/" + layer + ".png");
        int w = (int) Math.round(src.getWidth() * BG_SCALE), h = (int) Math.round(src.getHeight() * BG_SCALE);
        BufferedImage out = new BufferedImage(w * 2, h, layer.equals("far") ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        nearest(g);
        g.drawImage(src, 0, 0, w, h, null);
        g.drawImage(src, w * 2, 0, -w, h, null);
        g.dispose();
        return out;
    }

    /** The far picture (sky with its single sun or moon): scaled 1.5x, and the camera pans across it from one end of the area to the other. */
    public static BufferedImage farImage(String pack) {
        BufferedImage src = img(pack + "/bg/far.png");
        int w = (int) Math.round(src.getWidth() * 1.5), h = (int) Math.round(src.getHeight() * 1.5);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        nearest(g);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    public static void drawFar(Graphics2D g, BufferedImage far, double camX, double maxCam, int viewW, int viewH) {
        nearest(g);
        int pw = viewW * 4, ph = viewH * 4;
        double f = maxCam <= 0 ? 0 : Math.max(0, Math.min(1, camX / maxCam));
        int sx = (int) Math.round((far.getWidth() - pw) * f), sy = (int) ((far.getHeight() - ph) * 0.6);
        g.drawImage(far, 0, 0, viewW, viewH, sx, sy, sx + pw, sy + ph, null);
    }

    /** Draws a strip over the whole view, shifted by offset units (camera x times the layer's speed). */
    public static void drawStrip(Graphics2D g, BufferedImage strip, double offset, int viewW, int viewH) {
        nearest(g);
        int total = strip.getWidth(), pw = viewW * 4;
        int sx = ((int) Math.round(offset * 4) % total + total) % total;
        int first = Math.min(pw, total - sx);
        g.drawImage(strip, 0, 0, first / 4, viewH, sx, 0, sx + first, strip.getHeight(), null);
        if (first < pw) g.drawImage(strip, first / 4, 0, viewW, viewH, 0, 0, pw - first, strip.getHeight(), null);
    }

    // ------------------------------------------------------------------ the terrain
    private static void tile(Graphics2D g, String pack, String name, int col, int row, boolean mirror) {
        BufferedImage im = img(pack + "/tiles/" + name + ".png");
        if (im == null) return;
        int x = col * Level.TILE * 4, y = row * Level.TILE * 4, s = Level.TILE * 4;
        if (mirror) g.drawImage(im, x + s, y, -s, s, null); else g.drawImage(im, x, y, s, s, null);
    }

    /**
     * Paints every solid tile. Ground (everything joined to the floor) is the pack's top-and-soil with cliff edges; floating ledges are
     * its stone blocks. avoid[c] marks columns where props must not stand (spawns, hazards). g is scaled by 4 and moved for the margin;
     * this method works in whole picture pixels.
     */
    public static void paintTerrain(Graphics2D gUnits, String pack, boolean[][] solid, int cols, int rows, boolean[] avoid) {
        java.awt.geom.AffineTransform keep = gUnits.getTransform();
        gUnits.scale(0.25, 0.25);
        nearest(gUnits);
        boolean[][] ground = new boolean[rows][cols];
        for (int r = rows - 1; r >= 0; r--)
            for (int c = 0; c < cols; c++) ground[r][c] = solid[r][c] && (r == rows - 1 || ground[r + 1][c]);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!solid[r][c]) continue;
                boolean above = r > 0 && solid[r - 1][c], left = c > 0 && solid[r][c - 1], right = c < cols - 1 && solid[r][c + 1];
                boolean mir = ((c + r) & 1) == 1;
                if (ground[r][c]) {
                    if (!above) {
                        if (!left && c > 0) tile(gUnits, pack, "grass_cliff_left", c, r, false);
                        else if (!right && c < cols - 1) tile(gUnits, pack, "grass_cliff_right", c, r, false);
                        else tile(gUnits, pack, hash(c, 3) % 2 == 0 ? "grass_top_a" : "grass_top_b", c, r, mir);
                    } else if (!right && c < cols - 1 && r < rows - 1) tile(gUnits, pack, "soil_wall_right", c, r, false);
                    else if (!left && c > 0 && r < rows - 1) tile(gUnits, pack, "soil_wall_left", c, r, false);
                    else tile(gUnits, pack, hash(c, r) % 5 == 0 ? "soil_roots" : "soil_pebbles", c, r, mir);
                } else {
                    tile(gUnits, pack, above ? "moss_stone_fill" : "moss_stone_top", c, r, mir);
                }
            }
        }
        for (int c = 0; c < cols; c++) if (solid[rows - 1][c]) tile(gUnits, pack, hash(c, 99) % 5 == 0 ? "soil_roots" : "soil_pebbles", c, rows, ((c + rows) & 1) == 1);     // the ground goes on below the screen edge
        paintProps(gUnits, pack, solid, ground, cols, rows, avoid);
        gUnits.setTransform(keep);
    }

    /** props.txt of a pack: lines "name low|hang". */
    private static synchronized List<String[]> propList(String pack) {
        List<String[]> l = PROPS.get(pack);
        if (l != null) return l;
        l = new ArrayList<>();
        try (InputStream in = EnvArt.class.getResourceAsStream(ROOT + pack + "/props.txt")) {
            if (in != null) {
                BufferedReader br = new BufferedReader(new InputStreamReader(in));
                for (String line; (line = br.readLine()) != null; ) { String[] p = line.trim().split(" "); if (p.length == 2) l.add(p); }
            }
        } catch (Exception e) { /* no props */ }
        PROPS.put(pack, l);
        return l;
    }

    /** Plants, rocks and ruins standing on every surface, and roots hanging under the floating ledges. g works in picture pixels. */
    private static void paintProps(Graphics2D g, String pack, boolean[][] solid, boolean[][] ground, int cols, int rows, boolean[] avoid) {
        List<String[]> all = propList(pack), low = new ArrayList<>(), hang = new ArrayList<>();
        for (String[] p : all) (p[1].equals("hang") ? hang : low).add(p);
        for (int r = 1; r < rows; r++) {
            for (int c = 2; c < cols - 2; c += 3) {
                if (!solid[r][c] || solid[r - 1][c] || low.isEmpty() || avoid[c] || avoid[Math.max(0, c - 1)] || avoid[Math.min(cols - 1, c + 1)]) continue;
                int h = hash(c, r * 31 + 17);
                if (h % 100 < (ground[r][c] ? 38 : 55)) continue;
                BufferedImage p = img(pack + "/props/" + low.get(h / 100 % low.size())[0] + ".png");
                if (p == null) continue;
                int x = c * Level.TILE * 4 + (h / 7 % 24) - 12, y = r * Level.TILE * 4 - 61;           // feet at y = 61 of the 64 px frame
                if ((h / 13) % 2 == 0) g.drawImage(p, x, y, null); else g.drawImage(p, x + p.getWidth(), y, -p.getWidth(), p.getHeight(), null);
            }
            if (hang.isEmpty()) continue;
            for (int c = 0; c < cols; c++) {
                if (r < rows - 1 && solid[r][c] && !ground[r][c] && !solid[r + 1][c] && hash(c, r) % 3 == 0) {
                    BufferedImage p = img(pack + "/props/" + hang.get(hash(c, r + 5) % hang.size())[0] + ".png");
                    if (p != null) g.drawImage(p, c * Level.TILE * 4, (r + 1) * Level.TILE * 4 - 3, null);        // hanging things attach near y = 3
                }
            }
        }
    }

    // ------------------------------------------------------------------ the landmark and the particles
    /** The big landmark of the area (balete tree, gateway, crystals, idol): its lowest solid row stands on floorY, its middle at cx. */
    public static void drawLandmark(Graphics2D g, String pack, int camX, double cx, double floorY) {
        BufferedImage t = img(pack + "/tree.png");
        if (t == null) return;
        nearest(g);
        int bottom = t.getHeight() - 1;
        while (bottom > 0) { boolean any = false; for (int x = 0; x < t.getWidth() && !any; x++) any = (t.getRGB(x, bottom) >>> 24) != 0; if (any) break; bottom--; }
        double w = t.getWidth() / 4.0, h = t.getHeight() / 4.0, feet = (bottom + 1) / 4.0;
        g.drawImage(t, (int) Math.round(cx - camX - w / 2), (int) Math.round(floorY - feet + 0.5), (int) w, (int) h, null);
    }

    /** Drifting particles: clusters of the 4-frame animation (0.56 s loop) with different phases, across the whole view. */
    public static void drawParticles(Graphics2D g, String pack, double camX, int viewW, int viewH, long t) {
        nearest(g);
        int frame = (int) ((t * 1000 / 60 / 140) % 4);
        for (int i = 0; i < 9; i++) {
            BufferedImage e = img(pack + String.format("/fx/fx_%02d.png", (frame + i) % 4));
            if (e == null) return;
            double speed = 0.35 + (i % 3) * 0.15;
            double x = ((i * 53.0 - camX * speed) % (viewW + 32) + viewW + 32) % (viewW + 32) - 16;
            double y = ((i * 37.0 - t * (0.12 + (i % 4) * 0.03)) % (viewH + 16) + viewH + 16) % (viewH + 16) - 16;
            g.drawImage(e, (int) x, (int) y, 16, 16, null);
        }
    }

    /** The foreground picture (leaves, branches, stalactites in the corners), over everything. */
    public static void drawForeground(Graphics2D g, BufferedImage near, int viewW, int viewH) {
        if (near == null) return;
        nearest(g);
        g.drawImage(near, 0, 0, viewW, viewH, null);
    }
}

package sugilanon.tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.PrintWriter;
import java.util.Random;

import static sugilanon.tools.Cv.*;

/**
 * DEVELOPER TOOL: draws the UNIQUE art of the four made-up areas (sunset forest, crystal cave, haunted graveyard, Tikbalang lair) pixel by pixel:
 * their own terrain tiles, props, three-layer backgrounds, landmark, and the sheets / source masters / preview that go with a full pack.
 * Everything is drawn with hard-edged shapes in banded ramps and ordered dithering (see Cv), the same way the hand-made packs are painted.
 * Run by EnvBuilder after it has copied the base packs.
 */
public final class EnvArtist {
    static String out;
    static String src;                                         // where the larger master pictures and the sheets go (outside the game's classpath)

    private EnvArtist() { }

    public static void build(String outDir, String sourceDir) throws Exception {
        out = outDir; src = sourceDir;
        Cave.make(); Grave.make(); Lair.make();
        for (String env : new String[] { "forest", "sunset", "cave", "graveyard", "lair", "red" }) finish(env);
    }

    // ================================================================== saving
    static void save(Cv c, String env, String path, int scale) throws Exception {
        File f = new File(out + "/" + env + "/" + path + ".png");
        f.getParentFile().mkdirs();
        ImageIO.write(c.img(scale), "png", f);
    }
    static void master(Cv c, String env, String name, int scale) throws Exception {
        File f = new File(src + "/" + env + "/source_art/" + name + ".png");
        f.getParentFile().mkdirs();
        ImageIO.write(c.img(scale), "png", f);
    }
    static void props(String env, String... lines) throws Exception {
        try (PrintWriter w = new PrintWriter(new File(out + "/" + env + "/props.txt"))) { for (String l : lines) w.println(l); }
    }

    // ================================================================== shared painters
    /** A vertical dithered gradient over the whole canvas rows y0..y1. */
    static void skyGradient(Cv c, int y0, int y1, int[] stops) {
        int[] r = ramp(24, stops);
        for (int y = y0; y < y1; y++) for (int x = 0; x < c.w; x++) c.set(x, y, dither(r, (y - y0) / (double) (y1 - y0), x, y));
    }

    /** Dithered radial glow mixed into the existing pixels (strength 0..1 at the centre). */
    static void glow(Cv c, double cx, double cy, double rad, int color, double strength) {
        for (int y = (int) (cy - rad); y <= cy + rad; y++) for (int x = (int) (cx - rad); x <= cx + rad; x++) {
            double d = Math.hypot(x - cx, (y - cy) * 1.0) / rad;
            if (d >= 1 || !c.in(x, y)) continue;
            double f = (1 - d) * (1 - d) * strength;
            if (f > bayer(x, y) * 0.9 && c.solid(x, y)) c.set(x, y, mix(c.get(x, y) & 0xFFFFFF, color, 0.65));
        }
    }

    /** A mountain range: height from noise, banded fill top to bottom, bright rim along the top and on the slopes facing the light. */
    static void ridge(Cv c, int base, double amp, double freq, long seed, int[] fill, int rimColor, boolean transparentBelow) {
        int prev = base;
        for (int x = 0; x < c.w; x++) {
            int top = (int) (base - amp * fbm(x * freq, seed));
            for (int y = top; y < (transparentBelow ? top + 6 : c.h); y++) {
                double t = (y - top) / (double) Math.max(1, c.h - top);
                c.set(x, y, dither(fill, Math.min(1, t * 1.4), x, y));
            }
            if (top < prev) c.set(x, top, rimColor);                                        // rim on slopes that rise (facing the light)
            c.set(x, top, mix(c.get(x, top) & 0xFFFFFF, rimColor, 0.7));
            prev = top;
        }
    }

    /** A canopy: a cluster of shaded leaf balls with scalloped edge, lit from the top left. */
    static void canopy(Cv c, double cx, double cy, double r, int[] ramp, long seed) { canopy(c, cx, cy, r, ramp, seed, -0.6); }
    static void canopy(Cv c, double cx, double cy, double r, int[] ramp, long seed, double lx) {
        Random rn = rnd(seed);
        int n = (int) (r / 3) + 5;
        for (int i = 0; i < n; i++) {
            double a = rn.nextDouble() * Math.PI * 2, d = rn.nextDouble() * r * 0.62, rr = r * (0.34 + rn.nextDouble() * 0.2);
            c.blob(cx + Math.cos(a) * d * 1.25, cy + Math.sin(a) * d * 0.8, rr, rr * 0.82, ramp, lx, -0.8);
        }
        c.blob(cx - r * 0.1, cy - r * 0.1, r * 0.55, r * 0.45, ramp, lx, -0.8);
    }

    static void leafBlade(Cv c, int x, int y, int len, int dir, int col, int colLight) {
        for (int i = 0; i < len; i++) { int px = x + (int) (dir * (i * i) / (len * 2.5)), py = y - i; c.set(px, py, col); if (i < len - 2) c.set(px + 1, py, i % 2 == 0 ? colLight : col); }
    }

    // ================================================================== tiles (shared by the unique packs)
    static final class Pal {
        int[] soil, pebble, top, stone, vein; int topStyle; int mortar, accent;
    }

    static Cv soilTile(Pal p, long seed, boolean veins) {
        Cv c = new Cv(64, 64);
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) c.set(x, y, dither(p.soil, noise2(x / 7.0, y / 7.0, seed) * 0.8 + noise2(x / 2.5, y / 2.5, seed + 3) * 0.25, x, y));
        Random r = rnd(seed);
        for (int i = 0; i < 9; i++) { int px = 3 + r.nextInt(58), py = 3 + r.nextInt(58), s = 2 + r.nextInt(3); c.blob(px, py, s, s * 0.8, p.pebble, -0.6, -0.8); }
        if (veins) for (int k = 0; k < 4; k++) {                                    // roots or glowing ore veins crawling across
            double x = r.nextInt(64), y = 0; int col = p.vein[k % p.vein.length];
            for (int s = 0; s < 70; s++) { c.set((int) x, (int) y, col); x += Math.sin(s * 0.35 + k) * 0.9 + (k - 1.5) * 0.12; y += 0.95; if (x < 0 || x > 63) break; }
        }
        return c;
    }

    /** Soil topped with the area's own surface (style: 0 golden grass, 1 glowing moss + crystals, 2 dead grass + bones, 3 ash and embers). */
    static Cv topTile(Pal p, long seed, int variant) {
        Cv c = soilTile(p, seed, false);
        Random r = rnd(seed + 11 + variant);
        for (int x = 0; x < 64; x++) {
            int h = 8 + (int) (7 * noise2(x / 3.0, variant * 7.0, seed)) + (p.topStyle == 2 ? -2 : 0);
            for (int y = 0; y < h; y++) {
                double t = y / (double) h;
                int col = p.top[Math.min(p.top.length - 1, (int) (t * p.top.length))];
                if (p.topStyle == 0 && y > h - 3 && x % 2 == 0) continue;           // grass tips
                c.set(x, y, col);
            }
            if (p.topStyle == 0 || p.topStyle == 2) { int bl = 3 + r.nextInt(5); if (x % 3 == 0) leafBlade(c, x, h - 4, bl, r.nextInt(3) - 1, p.top[1], p.top[0]); }
        }
        if (p.topStyle == 1) for (int i = 0; i < 4; i++) { int x = 6 + i * 16 + r.nextInt(5); c.poly(p.top[0], x, 8, x + 2, 1, x + 4, 8); c.set(x + 2, 2, 0xFFFFFF); }
        if (p.topStyle == 2) for (int i = 0; i < 3; i++) { int x = 8 + r.nextInt(46), y = 16 + r.nextInt(20); c.ellipse(x, y, 2.5, 2, 0xD8D2C0); c.set(x - 1, y, 0x2A2420); c.set(x + 1, y, 0x2A2420); }
        if (p.topStyle == 3) for (int i = 0; i < 6; i++) c.set(2 + r.nextInt(60), 4 + r.nextInt(30), i % 2 == 0 ? 0xFF6A20 : 0xFFB040);
        for (int x = 0; x < 64; x++) { int y = 0; while (y < 63 && c.solid(x, y)) y++; }
        return c;
    }

    /** Voronoi stone (cave) or bricks (graveyard / lair). */
    static Cv stoneTile(Pal p, long seed, boolean top, boolean bricks) {
        Cv c = new Cv(64, 64);
        Random r = rnd(seed);
        if (!bricks) {
            int n = 9; double[][] s = new double[n][2];
            for (int i = 0; i < n; i++) { s[i][0] = (i % 3) * 22 + r.nextInt(14) - 4; s[i][1] = (i / 3) * 22 + r.nextInt(14) - 4; }
            for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) {
                double d1 = 1e9, d2 = 1e9; int k = 0;
                for (int i = 0; i < n; i++) for (int ox = -64; ox <= 64; ox += 64) for (int oy = -64; oy <= 64; oy += 64) {
                    double d = Math.hypot(x - s[i][0] - ox, y - s[i][1] - oy);
                    if (d < d1) { d2 = d1; d1 = d; k = i; } else if (d < d2) d2 = d;
                }
                if (d2 - d1 < 1.7) { c.set(x, y, p.stone[p.stone.length - 1]); continue; }
                double lit = 0.5 + ((s[k][0] - x) + (s[k][1] - y)) / 44.0, base = (k % 3) * 0.12;
                c.set(x, y, dither(p.stone, 1 - Math.max(0, Math.min(1, lit * 0.8 + base)), x, y));
            }
        } else {
            for (int row = 0; row < 4; row++) for (int col = -1; col < 3; col++) {
                int bx = col * 32 + (row % 2) * 16, by = row * 16;
                int tone = (int) (hash(row * 31 + col + seed) * 3);
                for (int y = by; y < by + 16; y++) for (int x = bx; x < bx + 32; x++) {
                    if (x < 0 || x > 63) continue;
                    boolean edgeL = x == bx, edgeT = y == by, edgeB = y == by + 15, edgeR = x == bx + 31;
                    int idx = 1 + tone;
                    if (edgeT || edgeL) idx = 0; else if (edgeB || edgeR) idx = p.stone.length - 2;
                    if (edgeB && false) idx = 0;
                    int cc = p.stone[Math.min(p.stone.length - 2, idx)];
                    if (edgeB || edgeR) cc = p.mortar;
                    c.set(x, y, cc);
                }
                for (int i = 0; i < 3; i++) c.set(bx + 3 + r.nextInt(26), by + 3 + r.nextInt(10), p.stone[p.stone.length - 2]);     // chips
            }
        }
        if (top) {                                                                                  // a cap of moss / ash / webs on the upper edge
            for (int x = 0; x < 64; x++) { int h = 4 + (int) (5 * noise2(x / 3.0, 3, seed)); for (int y = 0; y < h; y++) c.set(x, y, p.top[Math.min(p.top.length - 1, y * p.top.length / h)]); if (x % 5 == 0) for (int y = h; y < h + 3 + r.nextInt(4); y++) c.set(x, y, p.top[p.top.length - 1]); }
        }
        return c;
    }

    /** Cuts the sides of a tile in a jagged line, like the cliff and wall pieces of the hand-made packs (rows above `keep` stay whole). */
    static Cv cut(Cv full, boolean left, int keep, double start, double end, long seed, int edgeColor) {
        Cv c = full.copy();
        for (int y = keep; y < 64; y++) {
            double t = (y - keep) / (double) (64 - keep);
            int cutX = (int) (start + (end - start) * t + noise2(y / 3.0, 1, seed) * 5);
            for (int x = 0; x < cutX; x++) c.clearPx(left ? x : 63 - x, y);
        }
        for (int y = keep; y < 64; y++) for (int x = 0; x < 64; x++) {
            int xx = left ? x : 63 - x;
            if (c.solid(xx, y) && !c.solid(left ? xx - 1 : xx + 1, y) ) c.set(xx, y, edgeColor);
        }
        return c;
    }

    static void tileSet(String env, Pal p, int[] soilSeedBase, int surfaceVariantSeed) throws Exception {
        long s = surfaceVariantSeed;
        Cv a = topTile(p, s, 0), b = topTile(p, s + 100, 1);
        int edge = p.stone[p.stone.length - 1];
        save(a, env, "tiles/grass_top_a", 1); save(b, env, "tiles/grass_top_b", 1);
        save(cut(a, true, 12, 2, 24, s, edge), env, "tiles/grass_cliff_left", 1);
        save(cut(b, false, 12, 2, 24, s + 5, edge), env, "tiles/grass_cliff_right", 1);
        save(soilTile(p, s + 200, false), env, "tiles/soil_pebbles", 1);
        save(soilTile(p, s + 300, true), env, "tiles/soil_roots", 1);
        Cv w = soilTile(p, s + 400, false);
        save(cut(w, true, 0, 10, 14, s + 7, edge), env, "tiles/soil_wall_left", 1);
        save(cut(soilTile(p, s + 500, false), false, 0, 10, 14, s + 9, edge), env, "tiles/soil_wall_right", 1);
        boolean bricks = env.equals("graveyard") || env.equals("lair");
        save(stoneTile(p, s + 600, true, bricks), env, "tiles/moss_stone_top", 1);
        save(stoneTile(p, s + 700, false, bricks), env, "tiles/moss_stone_fill", 1);
        save(cut(stoneTile(p, s + 800, false, bricks), true, 0, 10, 14, s + 11, edge), env, "tiles/stone_wall_left", 1);
        save(cut(stoneTile(p, s + 900, false, bricks), false, 0, 10, 14, s + 13, edge), env, "tiles/stone_wall_right", 1);
    }

    // ================================================================== sheets, previews, source masters
    static void finish(String env) throws Exception {
        File base = new File(out + "/" + env);
        for (String sub : new String[] { "tiles", "props" }) {
            File[] fs = new File(base, sub).listFiles((d, n) -> n.endsWith(".png"));
            java.util.Arrays.sort(fs);
            int cols = 8, rows = (fs.length + cols - 1) / cols;
            BufferedImage sheet = new BufferedImage(cols * 64, rows * 64, BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = sheet.createGraphics();
            PrintWriter idx = new PrintWriter(new File(src + "/" + env + "/sheets/" + sub + "_index.txt").getParentFile().mkdirs() ? new File(src + "/" + env + "/sheets/" + sub + "_index.txt") : new File(src + "/" + env + "/sheets/" + sub + "_index.txt"));
            for (int i = 0; i < fs.length; i++) { g.drawImage(ImageIO.read(fs[i]), (i % cols) * 64, (i / cols) * 64, null); idx.println(i + " " + fs[i].getName() + " " + (i % cols) * 64 + " " + (i / cols) * 64); }
            idx.close(); g.dispose();
            ImageIO.write(sheet, "png", new File(src + "/" + env + "/sheets/" + env + "_" + sub + "64.png"));
        }
        // a preview scene: far, mid, landmark, a ground strip with props, near
        BufferedImage far = ImageIO.read(new File(base, "bg/far.png")), mid = ImageIO.read(new File(base, "bg/mid.png")), near = ImageIO.read(new File(base, "bg/near.png")), tree = ImageIO.read(new File(base, "tree.png"));
        BufferedImage pv = new BufferedImage(1024, 576, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = pv.createGraphics();
        g.drawImage(far, 0, 0, null); g.drawImage(mid, 0, 0, null);
        g.drawImage(tree, 560, 576 - 128 - tree.getHeight() + 8, null);
        BufferedImage ta = ImageIO.read(new File(base, "tiles/grass_top_a.png")), tb = ImageIO.read(new File(base, "tiles/grass_top_b.png")), fill = ImageIO.read(new File(base, "tiles/soil_pebbles.png"));
        for (int x = 0; x < 16; x++) { g.drawImage(x % 2 == 0 ? ta : tb, x * 64, 448, null); g.drawImage(fill, x * 64, 512, null); }
        String[] pl = new File(base, "props.txt").exists() ? new java.util.Scanner(new File(base, "props.txt")).useDelimiter("\\A").next().split("\n") : new String[0];
        int px = 20; for (String l : pl) { String[] t = l.trim().split(" "); if (t.length == 2 && t[1].equals("low") && px < 560) { File pf = new File(base, "props/" + t[0] + ".png"); if (pf.exists()) { g.drawImage(ImageIO.read(pf), px, 448 - 61, null); px += 72; } } }
        g.drawImage(near, 0, 0, null);
        g.dispose();
        File f = new File(src + "/" + env + "/Preview.png"); f.getParentFile().mkdirs();
        ImageIO.write(pv, "png", f);
    }
}

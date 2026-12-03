package sugilanon.tools;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.PrintWriter;
import java.util.Random;

/**
 * DEVELOPER TOOL (not used while playing): builds the environment art packs of the game, all in the format of the hand-made packs:
 * 64 x 64 tiles and props with hard alpha (0 or 255), three 1024 x 576 backgrounds (far = opaque sky, mid = transparent middle layer,
 * near = transparent foreground), one large landmark and 4 frames of a drifting-particle effect.
 * <ul>
 * <li>forest, sunset and red: the hand-made packs, copied as delivered;</li>
 * <li>graveyard and lair: the hand-made SUNSET pack re-lit pixel by pixel (cold moonlight, torch-lit dark) with their own drawn pieces added;</li>
 * <li>cave: the hand-made forest pack re-coloured (glowing teal moss, violet rock) with crystals, stalagmites and cave backgrounds drawn by {@link Cave}.</li>
 * </ul>
 * Rules learned from the packs: limited palette, dark outlines, square pixel clusters, hard alpha, no smooth gradients, no antialiasing.
 * Usage: java sugilanon.tools.EnvBuilder FOREST_DIR RED_DIR OUT_DIR SUNSET_DIR
 */
public final class EnvBuilder {
    interface Grade { int apply(int argb, double ty, String kind); }       // ty = vertical position 0..1 in the picture

    static String forest, red, out, sunsetDir;

    public static void main(String[] a) throws Exception {
        forest = a[0]; red = a[1]; out = a[2]; sunsetDir = a[3];
        pack("forest", (c, y, k) -> c);                                          // the hand-made bright forest, as delivered
        sunsetReal();                                                            // the hand-made sunset forest, as delivered
        gradedSunset("graveyard", EnvBuilder::night);                            // the sunset pack re-lit by a cold moon
        gradedSunset("lair", EnvBuilder::ember);                                 // the sunset pack in a torch-lit dark
        pack("cave", EnvBuilder::cave);                                          // the forest pack as a crystal cave
        graveExtras();
        redPack();
        EnvArtist.build(out, out + "/../env_source");
        System.out.println("done");
    }

    // ================================================================== colour helpers
    static int[] hsv(int c) { float[] f = Color.RGBtoHSB((c >> 16) & 255, (c >> 8) & 255, c & 255, null); return new int[] { (int) (f[0] * 360), (int) (f[1] * 100), (int) (f[2] * 100) }; }
    static int rgb(double h, double s, double v) { return 0xFF000000 | (Color.HSBtoRGB((float) (((h % 360) + 360) % 360 / 360.0), (float) Math.max(0, Math.min(1, s)), (float) Math.max(0, Math.min(1, v))) & 0xFFFFFF); }
    static int mix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }
    static int ramp(double t, int... stops) { t = Math.max(0, Math.min(0.9999, t)) * (stops.length - 1); int i = (int) t; return mix(stops[i], stops[i + 1], t - i); }
    static boolean sky(int[] hsv, double ty) { return ty < 0.75 && ((hsv[0] >= 165 && hsv[0] <= 265 && hsv[1] > 12) || (hsv[1] < 22 && hsv[2] > 70)); }

    // ------------------------------------------------------------------ the moods
    /** A cold moonlit night from the sunset pack: lightness picks a navy-to-pale-blue ramp, golden grass tips become pale dead grass. */
    static int night(int c, double ty, String kind) {
        int[] h = hsv(c); double lum = (0.3 * ((c >> 16) & 255) + 0.59 * ((c >> 8) & 255) + 0.11 * (c & 255)) / 255.0;
        if (kind.startsWith("prop:torch")) return c;
        if (kind.startsWith("bgfar") || kind.equals("bgmid")) return ramp(Math.pow(Math.min(1, lum * 1.25), 0.9), 0xFF050A18, 0xFF10203A, 0xFF24405E, 0xFF5878A0, 0xFFD0E4F4);
        if (h[1] > 48 && h[2] > 52) return mix(0xFF26362E, 0xFFB4C8A4, Math.min(1, lum * 1.3));
        return ramp(Math.pow(Math.min(1, lum * 1.35), 0.95), 0xFF060A18, 0xFF14263E, 0xFF2E4C68, 0xFF6A8CA4, 0xFFC8DCEC);
    }

    /** The torch-lit lair: nearly black red-brown; only the last light (sun, torch flame, grass tips) is ember orange. */
    static int ember(int c, double ty, String kind) {
        int[] h = hsv(c); double lum = (0.3 * ((c >> 16) & 255) + 0.59 * ((c >> 8) & 255) + 0.11 * (c & 255)) / 255.0;
        if (kind.startsWith("prop:torch")) return c;
        if (kind.startsWith("bgfar") || kind.equals("bgmid")) return ramp(Math.pow(Math.min(1, lum * 1.15), 1.1), 0xFF070304, 0xFF1A0A08, 0xFF3A1810, 0xFF6E3016, 0xFFC0602A);
        if (h[1] > 48 && h[2] > 52) return mix(0xFF4A2010, 0xFFE0802C, Math.min(1, lum * 1.3));
        return ramp(Math.pow(Math.min(1, lum * 1.2), 1.05), 0xFF080405, 0xFF1E0E0A, 0xFF402016, 0xFF6E3A22, 0xFFB86A38);
    }

    /** The crystal cave from the forest pack: slate-violet rock, glowing teal moss where the grass was, a dark cave instead of a sky. */
    static int cave(int c, double ty, String kind) {
        int[] h = hsv(c);
        if (kind.startsWith("bg") && sky(h, ty)) return mix(0xFF140E36, 0xFF30206A, Math.min(1, h[2] / 100.0));
        if (h[1] < 18) return rgb(250, 0.2, h[2] / 100.0 * 0.62);
        if (h[0] >= 60 && h[0] <= 175) return rgb(168 + (h[0] - 60) * 0.18, Math.min(1, h[1] / 100.0 * 0.95), Math.min(1, h[2] / 100.0 * 0.86));
        if (h[0] >= 165) return rgb(262, h[1] / 100.0 * 0.6, h[2] / 100.0 * 0.5);
        return rgb(268 + (h[0] - 20) * 0.3, h[1] / 100.0 * 0.36 + 0.08, h[2] / 100.0 * 0.46);
    }

    // ================================================================== reading, grading and writing
    static BufferedImage read(String path) throws Exception { return ImageIO.read(new File(path)); }

    static BufferedImage grade(BufferedImage src, Grade g, String kind) {
        BufferedImage o = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++)
            for (int x = 0; x < src.getWidth(); x++) {
                int p = src.getRGB(x, y);
                if ((p >>> 24) < 128) continue;                                                   // hard alpha: fully clear...
                int q = g.apply(0xFF000000 | p, y / (double) src.getHeight(), kind);
                o.setRGB(x, y, 0xFF000000 | (q & 0xFFFFFF));                                         // ...or fully solid
            }
        return o;
    }

    static void save(BufferedImage im, String dir, String name) throws Exception {
        File f = new File(out + "/" + dir + "/" + name + ".png");
        f.getParentFile().mkdirs();
        ImageIO.write(im, "png", f);
    }

    static void copy(String from, String to) throws Exception {
        File f = new File(out + "/" + to + ".png");
        f.getParentFile().mkdirs();
        ImageIO.write(ImageIO.read(new File(from)), "png", f);
    }

    static void index(String env, String[][] items) throws Exception {
        File f = new File(out + "/" + env + "/props.txt");
        f.getParentFile().mkdirs();
        try (PrintWriter w = new PrintWriter(f)) { for (String[] it : items) w.println(it[0] + " " + it[1]); }
    }

    /** A pack made from the FOREST pack with a grade (identity = as delivered). */
    static void pack(String env, Grade g) throws Exception {
        for (String t : new File(forest + "/tiles64").list()) save(grade(read(forest + "/tiles64/" + t), g, "tile:" + t), env + "/tiles", t.replace(".png", ""));
        for (String t : new File(forest + "/props64").list()) save(grade(read(forest + "/props64/" + t), g, "prop:" + t), env + "/props", t.replace(".png", ""));
        for (String b : new String[] { "far", "mid", "near" }) save(grade(read(forest + "/backgrounds/background_" + b + ".png"), g, "bg" + b), env + "/bg", b);
        save(grade(read(forest + "/large_props/balete_tree.png"), g, "tree"), env, "tree");
        particles(env);
        if (env.equals("forest")) index("forest", new String[][] { { "bamboo_cluster", "low" }, { "banana_plant", "low" }, { "broken_stump", "low" }, { "bush", "low" }, { "fern", "low" }, { "grass_tuft", "low" }, { "hollow_log", "low" },
                { "leaf_pile", "low" }, { "luminous_flowers", "low" }, { "moss_boulder", "low" }, { "mushrooms", "low" }, { "rock_cluster", "low" }, { "sapling", "low" }, { "stone_pedestal", "low" }, { "broken_arch", "low" }, { "hanging_roots", "hang" }, { "vine", "hang" } });
        System.out.println("pack " + env);
    }

    // ------------------------------------------------------------------ the sunset pack: as delivered, and re-lit for the graveyard and the lair
    static void sunsetReal() throws Exception {
        for (String t : new File(sunsetDir + "/tiles64").list()) copy(sunsetDir + "/tiles64/" + t, "sunset/tiles/" + t.replace(".png", ""));
        for (String t : new File(sunsetDir + "/props64").list()) copy(sunsetDir + "/props64/" + t, "sunset/props/" + t.replace(".png", ""));
        for (String b : new String[] { "far", "mid", "near" }) copy(sunsetDir + "/backgrounds/background_" + b + ".png", "sunset/bg/" + b);
        copy(sunsetDir + "/large_props/ruined_gateway.png", "sunset/tree");
        particles("sunset");
        index("sunset", new String[][] { { "dry_shrub", "low" }, { "dead_sapling", "low" }, { "dry_reeds", "low" }, { "dry_fern", "low" }, { "broken_stump", "low" }, { "hollow_log", "low" }, { "cracked_boulder", "low" },
                { "ruin_pillar", "low" }, { "root_arch", "low" }, { "bamboo_fence", "low" }, { "torch", "low" }, { "hanging_roots", "hang" } });
        System.out.println("pack sunset (hand-made)");
    }

    static void gradedSunset(String env, Grade g) throws Exception {
        for (String t : new File(sunsetDir + "/tiles64").list()) save(grade(read(sunsetDir + "/tiles64/" + t), g, "tile:" + t), env + "/tiles", t.replace(".png", ""));
        for (String t : new File(sunsetDir + "/props64").list()) save(grade(read(sunsetDir + "/props64/" + t), g, "prop:" + t), env + "/props", t.replace(".png", ""));
        for (String b : new String[] { "far", "mid", "near" }) save(grade(read(sunsetDir + "/backgrounds/background_" + b + ".png"), g, "bg" + b), env + "/bg", b);
        save(grade(read(sunsetDir + "/large_props/ruined_gateway.png"), g, "tree"), env, "tree");
        particles(env);
        System.out.println("pack " + env);
    }

    // ================================================================== drifting particles (4 frames, 64 x 64, sparse)
    static void particles(String env) throws Exception {
        int[][] colors = { { 0xFFFFF4B0, 0xFFE8FFA0 }, { 0xFFFFC070, 0xFFFFE6A0 }, { 0xFFB8FF90, 0xFFE8FFB0 }, { 0xFFFF8A3A, 0xFFB86A4A }, { 0xFF9CF0FF, 0xFFE0B0FF } };
        String[] names = { "forest", "sunset", "graveyard", "lair", "cave" };
        int idx = java.util.Arrays.asList(names).indexOf(env);
        if (idx < 0) return;
        Random r = new Random(env.hashCode());
        int n = 7; int[] px = new int[n], py = new int[n], ph = new int[n], big = new int[n];
        for (int i = 0; i < n; i++) { px[i] = 4 + r.nextInt(56); py[i] = 4 + r.nextInt(56); ph[i] = r.nextInt(4); big[i] = r.nextInt(3); }
        for (int f = 0; f < 4; f++) {
            BufferedImage im = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            for (int i = 0; i < n; i++) {
                int x = px[i] + (int) Math.round(Math.sin((f + ph[i]) * 1.6) * 2), y = ((py[i] - f * 3 - ph[i] * 2) % 64 + 64) % 64;
                int c = colors[idx][i % 2];
                boolean twinkle = (f + ph[i]) % 4 == 0;
                if (env.equals("graveyard")) { for (int dx = 0; dx < 2; dx++) for (int dy = 0; dy < 2; dy++) put(im, x + dx, y + dy, c); if (twinkle) { put(im, x - 1, y, 0xFF5A8A3A); put(im, x + 2, y + 1, 0xFF5A8A3A); } }
                else if (env.equals("cave")) { put(im, x, y, c); if (big[i] == 0 || twinkle) { put(im, x - 1, y, c); put(im, x + 1, y, c); put(im, x, y - 1, c); put(im, x, y + 1, c); } }
                else { put(im, x, y, c); if (big[i] == 0) put(im, x + 1, y, c); if (big[i] == 1) put(im, x, y + 1, c); }
            }
            save(im, env + "/fx", "fx_0" + f);
        }
    }
    static void put(BufferedImage im, int x, int y, int c) { if (x >= 0 && y >= 0 && x < im.getWidth() && y < im.getHeight()) im.setRGB(x, y, c); }

    // ================================================================== gravestones for the graveyard
    static Graphics2D g2(BufferedImage im) { Graphics2D g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF); return g; }
    static void poly(Graphics2D g, int c, int... xy) { Polygon p = new Polygon(); for (int i = 0; i < xy.length; i += 2) p.addPoint(xy[i], xy[i + 1]); g.setColor(new Color(c)); g.fillPolygon(p); }
    static void outline(BufferedImage im, int c) {
        BufferedImage copy = new BufferedImage(im.getWidth(), im.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) copy.setRGB(x, y, im.getRGB(x, y));
        for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) {
            if ((copy.getRGB(x, y) >>> 24) != 0) continue;
            for (int[] d : new int[][] { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } }) {
                int nx = x + d[0], ny = y + d[1];
                if (nx >= 0 && ny >= 0 && nx < im.getWidth() && ny < im.getHeight() && (copy.getRGB(nx, ny) >>> 24) != 0) { im.setRGB(x, y, c); break; }
            }
        }
    }

    static BufferedImage gravestone(int kind, long seed) {
        BufferedImage im = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = g2(im);
        int light = 0xFF8E9AAE, mid = 0xFF6A7690, dark = 0xFF424C64;
        Random r = new Random(seed);
        if (kind == 0) {
            poly(g, mid, 22, 61, 22, 28, 26, 20, 32, 17, 38, 20, 42, 28, 42, 61);
            poly(g, light, 22, 61, 22, 28, 26, 20, 32, 17, 32, 61);
            g.setColor(new Color(dark)); g.fillRect(36, 30, 6, 31); g.fillRect(28, 32, 8, 2); g.fillRect(31, 28, 2, 10);
        } else if (kind == 1) {
            poly(g, mid, 28, 61, 28, 36, 18, 36, 18, 28, 28, 28, 28, 14, 36, 14, 36, 28, 46, 28, 46, 36, 36, 36, 36, 61);
            poly(g, light, 28, 61, 28, 36, 18, 36, 18, 28, 28, 28, 28, 14, 31, 14, 31, 61);
            g.setColor(new Color(dark)); g.fillRect(34, 38, 2, 23); g.fillRect(36, 30, 10, 2);
        } else {
            poly(g, mid, 20, 61, 24, 24, 42, 26, 44, 61);
            poly(g, light, 20, 61, 24, 24, 32, 25, 32, 61);
            g.setColor(new Color(dark)); g.fillRect(36, 28, 7, 33); g.fillRect(27, 34, 10, 1); g.fillRect(27, 39, 8, 1); g.fillRect(27, 44, 9, 1);
        }
        poly(g, 0xFF2C3A4A, 14, 61, 18, 56, 46, 56, 50, 61);
        for (int i = 0; i < 9; i++) { g.setColor(new Color(i % 2 == 0 ? 0xFF4A7A52 : 0xFF2E5C46)); g.fillRect(16 + r.nextInt(32), 52 + r.nextInt(8), 2, 1); }
        g.dispose();
        outline(im, 0xFF080C16);
        return im;
    }

    static void graveExtras() throws Exception {
        save(gravestone(0, 1), "graveyard/props", "gravestone");
        save(gravestone(1, 2), "graveyard/props", "grave_cross");
        save(gravestone(2, 3), "graveyard/props", "grave_slab");
    }

    // ================================================================== the red final pack in the same layout
    static void redPack() throws Exception {
        for (String t : new File(red + "/tiles64").list()) save(read(red + "/tiles64/" + t), "red/tiles", t.replace(".png", ""));
        for (String t : new File(red + "/props64").list()) save(read(red + "/props64/" + t), "red/props", t.replace(".png", ""));
        for (String b : new String[] { "far", "mid", "near" }) save(read(red + "/backgrounds/background_" + b + ".png"), "red/bg", b);
        save(read(red + "/large_props/kapre_tree.png"), "red", "tree");
        for (int i = 0; i < 4; i++) save(read(red + "/effects64/embers/embers_0" + i + ".png"), "red/fx", "fx_0" + i);
        index("red", new String[][] { { "ash_fern", "low" }, { "thorn_bush", "low" }, { "charred_sapling", "low" }, { "cracked_boulder", "low" }, { "red_fungi", "low" }, { "coal_pile", "low" }, { "charred_log", "low" },
                { "split_stump", "low" }, { "broken_brazier", "low" }, { "ruin_pillar", "low" }, { "warning_stone", "low" }, { "hanging_roots", "hang" } });
    }
}

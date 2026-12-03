package sugilanon.menu;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/**
 * THE MAIN MENU SCENE: you stand deep inside a frozen cave and look out of its mouth at a silent pine forest under a huge moon.
 * A bare tree leans over the moon, a lantern hangs from a pole beside a weathered stone, and cold fog lies among the far trees.
 * Far away at the edge of the forest, two tiny red eyes watch the cave.
 *
 * The scenery is painted once at twice the game's pixel density (640 x 360, with pixel-art dithering) in three layers:
 *   SKY   = sky, moon, far forest and fog,    TREE = the bare tree (it sways),    FRAME = the icy cave rim, rocks, near pines and floor.
 * The layers drift by different tiny amounts. Everything that moves - snow, fog, lantern, the little fire, sparkles, stars -
 * is calculated from one smooth time counter and drawn as small soft shapes, so the menu stays light on the CPU.
 */
final class MenuCave {
    private static final int PW = 640, PH = 360;                       // painting size (twice the game's 320 x 180)
    private static final int[][] BAYER = { { 0, 8, 2, 10 }, { 12, 4, 14, 6 }, { 3, 11, 1, 9 }, { 15, 7, 13, 5 } };
    // animated things, in game units (320 x 180)
    private static final double MOON_X = 100, MOON_Y = 33;
    private static final double LANTERN_X = 84.5, LANTERN_Y = 112;     // where the lantern hangs from its pole
    private static final double FIRE_X = 108, FIRE_Y = 133;

    private static BufferedImage scene, tree;                       // scene = sky + cave frame in one opaque picture, tree = the swaying tree on its own
    private static BufferedImage sScene, sTree;                     // the same, made bigger once (the tree only as a small cut-out)
    private static int treeX0, treeY0, treeW, treeH;
    private static BufferedImage sky;
    private static int scaledK;

    private MenuCave() { }

    // ================================================================== helpers
    private static int rgb(int r, int g, int b) { return 0xFF000000 | (cl(r) << 16) | (cl(g) << 8) | cl(b); }
    private static int cl(int v) { return Math.max(0, Math.min(255, v)); }
    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
    private static double smooth(double t) { t = clamp(t, 0, 1); return t * t * (3 - 2 * t); }

    private static int mix(int a, int b, double t) {
        t = clamp(t, 0, 1);
        return rgb((int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t), (int) ((a & 255) * (1 - t) + (b & 255) * t));
    }

    private static int mul(int c, double f) { return rgb((int) (((c >> 16) & 255) * f), (int) (((c >> 8) & 255) * f), (int) ((c & 255) * f)); }

    private static double hash01(int x, int y, int seed) {
        int h = x * 73856093 ^ y * 19349663 ^ seed * 83492791;
        h ^= h >>> 13; h *= 0x5bd1e995; h ^= h >>> 15;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    private static double noise(double x, double y, int seed) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double fx = smooth(x - xi), fy = smooth(y - yi);
        double a = hash01(xi, yi, seed), b = hash01(xi + 1, yi, seed), c = hash01(xi, yi + 1, seed), d = hash01(xi + 1, yi + 1, seed);
        return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fy;
    }

    private static double fbm(double x, double y, int seed) {
        return noise(x, y, seed) * 0.5 + noise(x * 2.1, y * 2.1, seed + 7) * 0.28 + noise(x * 4.3, y * 4.3, seed + 13) * 0.14 + noise(x * 8.7, y * 8.7, seed + 29) * 0.08;
    }

    private static int dither(int a, int b, double t, int x, int y) { return t > (BAYER[y & 3][x & 3] + 0.5) / 16.0 ? b : a; }

    private static void put(int[] px, int x, int y, int c) { if (x >= 0 && y >= 0 && x < PW && y < PH) px[y * PW + x] = c; }

    private static void over(int[] px, int x, int y, int c, double a) {
        if (x < 0 || y < 0 || x >= PW || y >= PH || a <= 0) return;
        int old = px[y * PW + x], oa = old >>> 24;
        if (oa == 0) { px[y * PW + x] = (c & 0xFFFFFF) | (cl((int) (a * 255)) << 24); return; }
        px[y * PW + x] = (mix(old, c, a) & 0xFFFFFF) | (Math.max(oa, cl((int) (a * 255))) << 24);
    }

    private static BufferedImage image(int[] px, boolean alpha) {
        BufferedImage img = new BufferedImage(PW, PH, alpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        img.setRGB(0, 0, PW, PH, px, 0, PW);
        return img;
    }

    // ================================================================== the shape of the cave mouth
    private static final double WCX = 306, WCY = 130, WRX = 208, WRY = 112;

    /** 1.0 exactly on the rim of the cave mouth, below 1 inside the opening, above 1 inside the rock. */
    private static double windowDist(int x, int y) {
        double ax = (x - WCX) / WRX, ay = (y - WCY) / WRY, ang = Math.atan2(ay, ax);
        double warp = 1 + 0.11 * (fbm(x * 0.018, y * 0.018, 301) - 0.5) * 2 + 0.035 * Math.sin(ang * 7 + 1) + 0.03 * Math.sin(ang * 13);
        return Math.sqrt(ax * ax + ay * ay) / warp;
    }

    /** y of the ridge where the cave floor begins, at this x. */
    private static double ridge(double x) { return 226 + 22 * Math.sin(clamp((x - 90) / 430.0, 0, 1) * Math.PI) - 6 * Math.exp(-Math.pow((x - 130) / 40.0, 2)); }

    // ================================================================== painting the layers
    private static synchronized void build() {
        if (scene != null) return;
        int[] a = new int[PW * PH], b = new int[PW * PH], c = new int[PW * PH];
        paintSky(a);
        paintTree(b);
        BufferedImage skyImg = image(a, false);
        sky = skyImg;                                                            // (paintFrame needs nothing from it any more, but keep the name)
        paintFrame(c);
        BufferedImage both = new BufferedImage(PW, PH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = both.createGraphics();
        g.drawImage(skyImg, 0, 0, null);
        g.drawImage(image(c, true), 0, 0, null);
        g.dispose();
        scene = both;
        int x0 = PW, y0 = PH, x1 = 0, y1 = 0;                                   // the tree is cut out of its big picture (it is mostly empty)
        for (int y = 0; y < PH; y++) for (int x = 0; x < PW; x++) if ((b[y * PW + x] >>> 24) > 0) { x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); }
        treeX0 = Math.max(0, x0 - 2); treeY0 = Math.max(0, y0 - 2); treeW = Math.min(PW, x1 + 3) - treeX0; treeH = Math.min(PH, y1 + 3) - treeY0;
        tree = image(b, true).getSubimage(treeX0, treeY0, treeW, treeH);
    }

    // ---------------------------------------------------------------- SKY: dusk-blue gradient, stars, the big moon, layers of far pines and fog
    private static void paintSky(int[] px) {
        int[] bands = { rgb(10, 22, 40), rgb(16, 34, 58), rgb(26, 52, 82), rgb(42, 76, 108), rgb(62, 98, 128) };
        for (int y = 0; y < PH; y++)
            for (int x = 0; x < PW; x++) {
                double t = clamp(y / 232.0, 0, 1) * (bands.length - 1);
                int band = Math.min((int) t, bands.length - 2);
                int col = dither(bands[band], bands[band + 1], t - band, x, y);
                double glow = Math.exp(-Math.hypot(x - 200, y - 66) / 110.0);                           // the moon lights the sky around it
                col = mix(col, rgb(120, 156, 196), glow * 0.34);
                put(px, x, y, col);
            }
        for (int i = 0; i < 140; i++) {                                                                   // stars
            int sx = (int) (hash01(i, 1, 310) * PW), sy = (int) (hash01(i, 2, 310) * 150);
            if (Math.hypot(sx - 200, sy - 66) < 70) continue;
            put(px, sx, sy, mix(rgb(120, 150, 200), rgb(235, 245, 255), hash01(i, 3, 310)));
        }
        // the moon: a bright disc with soft craters and a dithered halo
        double mx = 200, my = 66, mr = 25;
        for (int y = (int) (my - 70); y <= my + 70; y++)
            for (int x = (int) (mx - 70); x <= mx + 70; x++) {
                double d = Math.hypot(x - mx, y - my);
                if (d > mr && d < 70 && x >= 0 && y >= 0 && x < PW && y < PH) {
                    double w = Math.pow(1 - (d - mr) / (70 - mr), 2.0);
                    if (w * 0.9 > (BAYER[y & 3][x & 3] + 0.5) / 16.0) put(px, x, y, mix(px[y * PW + x], rgb(168, 200, 232), 0.55));
                }
            }
        for (int y = (int) (my - mr); y <= my + mr; y++)
            for (int x = (int) (mx - mr); x <= mx + mr; x++) {
                double dx = (x - mx) / mr, dy = (y - my) / mr, d = Math.hypot(dx, dy);
                if (d > 1) continue;
                double shade = clamp(0.9 - 0.25 * (dx * 0.7 + dy * 0.7), 0.5, 1);
                int col = mix(rgb(196, 214, 240), rgb(250, 252, 255), shade * shade);
                double cr = fbm(x * 0.09, y * 0.09, 320);
                if (cr > 0.6) col = mul(col, 0.9);                                                        // maria
                if (cr < 0.28) col = mix(col, rgb(255, 255, 255), 0.35);
                put(px, x, y, col);
            }
        // far forest: five rows of pines, each row paler and hazier toward the horizon
        int[] rowBase = { 188, 196, 204, 212, 222 };
        for (int row = 0; row < 5; row++) {
            double far = 1 - row / 4.0;                                                                   // 1 = farthest
            int dark = mix(rgb(6, 16, 30), rgb(40, 72, 100), far * 0.85), lit = mix(rgb(12, 28, 46), rgb(70, 108, 138), far * 0.85);
            for (int cx = -10 + (row * 11) % 24; cx < PW + 20; cx += 15 + row * 2 + (int) (hash01(cx, row, 330) * 6)) {
                double h = 38 + hash01(cx, row, 331) * 36 + (4 - row) * 7, hw = 7 + h * 0.13;
                pine(px, cx, rowBase[row], h, hw, dark, lit, 6, false);
            }
            for (int y = rowBase[row] - 40; y <= rowBase[row] + 4; y++)                                    // fog settling between the rows
                for (int x = 0; x < PW; x++) {
                    double f = Math.exp(-Math.pow((y - (rowBase[row] - 4)) / 16.0, 2)) * (0.16 + 0.12 * far) * (0.7 + 0.5 * fbm(x * 0.012, y * 0.05, 335 + row));
                    px[y * PW + x] = mix(px[y * PW + x], rgb(96, 132, 164), f);
                }
        }
    }

    /** One snow-dusted pine. snowSide: light hits the left side of every tier. */
    private static void pine(int[] px, double cx, double baseY, double h, double halfW, int dark, int lit, int tiers, boolean snowy) {
        for (int t = 0; t < tiers; t++) {
            double apex = baseY - h + t * h * (0.78 / tiers), bottom = apex + h * 0.34 + t * 0.5;
            if (t == tiers - 1) bottom = baseY;
            double hw = halfW * (0.30 + 0.70 * (t + 1) / tiers);
            for (int y = (int) apex; y <= (int) bottom; y++) {
                double f = (y - apex) / Math.max(1.0, bottom - apex), w = hw * f;
                double jag = (hash01(y, (int) cx, 340 + t) - 0.5) * 1.6;
                for (int x = (int) (cx - w - jag); x <= cx + w + jag; x++) {
                    double u = (x - cx) / Math.max(1.0, w);
                    double light = clamp(0.5 - u * 0.55 - (1 - f) * 0.1, 0, 1);
                    int col = mix(dark, lit, light * (snowy ? 1.0 : 0.85));
                    if (snowy && u < -0.2 && hash01(x, y, 345) < 0.55) col = mix(col, rgb(150, 190, 220), 0.5 * light);
                    if (y == (int) bottom - 0 && f > 0.9) col = mul(col, 0.7);
                    put(px, x, y, col);
                }
            }
        }
        for (int y = (int) baseY - 2; y <= baseY + 2; y++) put(px, (int) cx, y, dark);
    }

    // ---------------------------------------------------------------- TREE: a big bare tree bending over the moon (this layer sways)
    private static void paintTree(int[] px) {
        branch(px, 222, 214, -1.9, 62, 8.5, 0, 1);                                                      // the trunk leans up and to the left
        branch(px, 190, 128, -0.8, 56, 4.0, 1, 2);                                                       // a long branch reaching right over the moon
        branch(px, 204, 104, -2.5, 34, 3.2, 1, 3);
        branch(px, 182, 150, -2.9, 30, 3.0, 1, 4);
        // a crow sitting on a branch (dark shape, one tiny red eye)
        double bx = 262, by = 92;
        for (int y = -9; y <= 9; y++) for (int x = -9; x <= 12; x++) {
            double u = x / 9.5, v = y / 6.0;
            if (u * u + v * v < 1) over(px, (int) bx + x, (int) by + y, rgb(3, 8, 14), 1);
        }
        for (int y = -5; y <= 5; y++) for (int x = 0; x <= 7; x++) if (x * x / 36.0 + y * y / 25.0 < 1) over(px, (int) bx + 9 + x, (int) by - 6 + y, rgb(3, 8, 14), 1);
        for (int i = 0; i < 5; i++) over(px, (int) bx + 16 + i, (int) by - 6 + i / 2, rgb(3, 8, 14), 1);
        over(px, (int) bx + 12, (int) by - 7, rgb(255, 60, 40), 1);
    }

    private static void branch(int[] px, double x, double y, double angle, double len, double thick, int depth, int seed) {
        if (thick < 0.7 || depth > 5) return;
        int steps = (int) (len * 1.2);
        double cx = x, cy = y, a = angle;
        for (int s = 0; s < steps; s++) {
            double t = s / (double) steps, th = thick * (1 - t * 0.55);
            a += (noise(s * 0.08 + seed, depth * 3.1, 350 + seed) - 0.5) * 0.09;                          // crooked, gnarled growth
            cx += Math.cos(a); cy += Math.sin(a) * 0.9;
            for (double oy = -th; oy <= th; oy += 0.5)
                for (double ox = -th; ox <= th; ox += 0.5) {
                    if (ox * ox + oy * oy > th * th) continue;
                    double rim = clamp((-ox - oy * 0.3) / (th + 0.01), 0, 1);                               // moonlight edge on the upper left
                    over(px, (int) (cx + ox), (int) (cy + oy), mix(rgb(3, 8, 14), rgb(44, 80, 112), rim * 0.55), 1);
                }
            if (s > steps * 0.25 && hash01(s, depth, 360 + seed) < 0.035) branch(px, cx, cy, a + (hash01(s, depth, 361 + seed) - 0.5) * 1.8, len * 0.5, th * 0.62, depth + 1, seed + s);
        }
        if (depth < 4) branch(px, cx, cy, a + 0.45, len * 0.45, thick * 0.5, depth + 1, seed + 7);
        if (depth < 4) branch(px, cx, cy, a - 0.5, len * 0.42, thick * 0.45, depth + 1, seed + 11);
    }

    // ---------------------------------------------------------------- FRAME: icy cave rim, floor ledges, near pines and props
    private static void paintFrame(int[] px) {
        for (int y = 0; y < PH; y++)
            for (int x = 0; x < PW; x++) {
                double d = windowDist(x, y), rid = ridge(x);
                boolean opening = d < 1.0 && y < rid;
                if (opening) continue;
                double depth = (d - 1.0) * 150;                                                          // how many pixels deep inside the rock
                int rock = mix(rgb(2, 6, 12), rgb(8, 18, 30), fbm(x * 0.03, y * 0.03, 370));
                if (y >= rid && d < 1.2) {                                                               // the cave floor below the ridge
                    double fy = y - rid;
                    rock = mix(rgb(10, 24, 40), rgb(4, 10, 20), clamp(fy / 90.0, 0, 1));
                    rock = mix(rock, rgb(24, 52, 78), 0.2 * fbm(x * 0.05, y * 0.08, 371));
                    if (fy < 5) rock = mix(rock, rgb(110, 164, 206), (1 - fy / 5.0) * 0.8);              // frost on the lip of the ridge
                }
                if (d >= 1.0 && depth < 18 && y < rid + 8) {                                              // the icy rim around the opening
                    double band = Math.exp(-depth / 6.5);
                    double lump = fbm(x * 0.08, y * 0.08, 372);
                    double lit = clamp(0.25 + 0.75 * lump + (y > WCY ? 0.25 : 0) + ((x - WCX) > 0 ? 0.05 : 0.1), 0, 1);
                    int ice = mix(rgb(20, 48, 74), rgb(110, 168, 210), lit);
                    if (depth < 1.8) ice = mix(ice, rgb(214, 238, 255), 0.55 * lit);                    // bright edge
                    rock = mix(rock, ice, clamp(band * 1.05, 0, 0.95));
                    if (fbm(x * 0.15, y * 0.15, 373) > 0.62 && depth < 9) rock = mix(rock, rgb(190, 222, 245), 0.3);     // snow clumps
                }
                if (d >= 1.0 && depth < 80) rock = mul(rock, 0.55 + 0.45 * Math.exp(-depth / 40.0));
                int a = 255;
                px[y * PW + x] = (a << 24) | (rock & 0xFFFFFF);
            }
        // icicles hanging from the top of the opening
        for (int i = 0; i < 26; i++) {
            double ix = 140 + hash01(i, 1, 380) * 360;
            int iy = 0;
            for (int y = 0; y < 120; y++) if ((px[y * PW + (int) ix] >>> 24) == 0) { iy = y; break; }
            double len = 6 + hash01(i, 2, 381) * 16, w = 1.5 + hash01(i, 3, 382) * 2;
            for (int k = 0; k < len; k++) for (double ox = -w * (1 - k / len); ox <= w * (1 - k / len); ox += 0.5) over(px, (int) (ix + ox), iy + k, mix(rgb(60, 110, 150), rgb(200, 230, 250), 0.55 - k / len * 0.4), 0.95);
        }
        // big snowy pines standing on the rim of the cave, on both sides
        pine(px, 112, 214, 150, 36, rgb(3, 10, 20), rgb(46, 92, 128), 9, true);
        pine(px, 82, 200, 118, 28, rgb(3, 10, 20), rgb(40, 84, 118), 8, true);
        pine(px, 454, 224, 190, 42, rgb(3, 10, 20), rgb(46, 92, 128), 10, true);
        pine(px, 492, 210, 150, 32, rgb(3, 10, 20), rgb(40, 84, 118), 9, true);
        pine(px, 424, 232, 112, 26, rgb(3, 10, 20), rgb(36, 76, 108), 8, true);
        // ledges and slabs on the cave floor
        slab(px, 150, 268, 66, 10, 0.0, 400); slab(px, 98, 252, 46, 8, -0.1, 401); slab(px, 262, 286, 78, 10, 0.05, 402);
        slab(px, 420, 276, 54, 8, 0.1, 403); slab(px, 330, 300, 86, 8, 0.0, 404); slab(px, 480, 250, 34, 7, 0.0, 405);
        // props: lantern pole, weathered stone, unlit campfire logs
        for (int y = 228; y < 282; y++) { over(px, 168, y, rgb(30, 40, 52), 1); over(px, 169, y, rgb(70, 94, 120), 1); }
        for (int k = 0; k < 14; k++) { over(px, 168 + k, 226 - (int) (Math.sin(k / 14.0 * Math.PI) * 5), rgb(46, 60, 76), 1); over(px, 168 + k, 227 - (int) (Math.sin(k / 14.0 * Math.PI) * 5), rgb(88, 112, 138), 1); }
        for (int y = 236; y < 284; y++)
            for (int x = 182; x < 202; x++) {
                double u = (x - 192) / 10.0, top = 236 + 8 * (1 - Math.sqrt(Math.max(0, 1 - u * u)));
                if (y < top) continue;
                int col = mix(rgb(28, 44, 62), rgb(88, 114, 138), clamp(0.4 - u * 0.5 + (fbm(x * 0.2, y * 0.2, 410) - 0.5) * 0.6, 0, 1));
                if (y < top + 2) col = mix(col, rgb(170, 204, 228), 0.5);
                over(px, x, y, col, 1);
            }
        for (int l = 0; l < 3; l++) {                                                                       // three logs piled like a fire that went out
            double ang = -0.5 + l * 0.55, lx = 204, ly = 268 + l * 1.2;
            for (int k = -16; k <= 16; k++) for (int th = -2; th <= 2; th++) {
                double x = lx + k * Math.cos(ang) - th * Math.sin(ang), y = ly + k * Math.sin(ang) * 0.5 + th * Math.cos(ang);
                over(px, (int) x, (int) y, mix(rgb(26, 16, 14), rgb(76, 54, 40), clamp(0.5 - th * 0.2 + (fbm(k * 0.2, th, 411) - 0.5), 0, 1)), 1);
            }
        }
        // the outer edges stay completely dark, like the black around a photograph
        for (int y = 0; y < PH; y++)
            for (int x = 0; x < PW; x++) {
                double nx = (x - PW / 2.0) / (PW * 0.58), ny = (y - PH / 2.0) / (PH * 0.62), v = clamp((Math.sqrt(nx * nx + ny * ny) - 0.75) / 0.35, 0, 1);
                if (v <= 0) continue;
                int c = px[y * PW + x];
                if ((c >>> 24) == 0) continue;
                px[y * PW + x] = (c & 0xFF000000) | (mul(c, 1 - smooth(v)) & 0xFFFFFF);
            }
    }

    private static void slab(int[] px, double cx, double cy, double rx, double ry, double tilt, int seed) {
        for (int y = (int) (cy - ry - 4); y <= cy + ry + 8; y++)
            for (int x = (int) (cx - rx - 4); x <= cx + rx + 4; x++) {
                double u = (x - cx) / rx, v = (y - cy) / ry + tilt * u, lump = 1 + (fbm(x * 0.06, y * 0.1, seed) - 0.5) * 0.4;
                if (u * u + v * v > lump * lump) continue;
                double top = clamp(1 - (v + 1) * 1.7, 0, 1);
                int col = mix(rgb(8, 18, 30), rgb(30, 62, 92), clamp(0.3 + 0.4 * (fbm(x * 0.12, y * 0.12, seed + 3) - 0.5) - v * 0.35, 0, 1));
                if (top > 0) col = mix(col, rgb(120, 176, 214), top * 0.75);                                // frost on the top edge
                over(px, x, y, col, 1);
            }
    }

    // ================================================================== bringing it to life
    private static void prepareScaled(int k) {
        if (sScene != null && scaledK == k) return;
        int f2 = k / 2;                                                                                  // exactly 2 screen pixels per painted pixel at k = 4: no shimmering patterns
        sScene = scaled(scene, PW * k / 2, PH * k / 2, false);
        sTree = scaled(tree, treeW * k / 2, treeH * k / 2, true);
        scaledK = k;
    }

    private static BufferedImage scaled(BufferedImage src, int w, int h, boolean alpha) {
        BufferedImage out = new BufferedImage(w, h, alpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    static void draw(Graphics2D g, long tickL) {
        build();
        double t = tickL;
        AffineTransform at = g.getTransform();
        int k = Math.max(1, (int) Math.round(at.getScaleX()));
        prepareScaled(k);
        Object oldAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Object oldHint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        double sway = Math.sin(t * 0.0035);                                                              // a breath of camera drift, a few screen pixels

        g.setTransform(new AffineTransform());
        g.drawImage(sScene, (int) Math.round(-sway * 1.2 * k), 0, null);                                  // the whole picture drifts a hair (the edges are black anyway)
        // the tree sways, hardly at all, around the foot of its trunk
        AffineTransform tr = new AffineTransform();
        tr.translate(Math.round((treeX0 * k / 2.0) - sway * 1.8 * k), Math.round(treeY0 * k / 2.0));
        tr.rotate(Math.sin(t * 0.011) * 0.0034 + Math.sin(t * 0.027) * 0.0013, (222 - treeX0) * k / 2.0, (214 - treeY0) * k / 2.0);
        g.setTransform(tr);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(sTree, 0, 0, null);
        g.setTransform(at);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        drawSkyLife(g, t);
        drawFog(g, t);
        drawFire(g, t);
        drawLantern(g, t);
        drawEyes(g, t);
        drawSnow(g, t);
        drawSparkles(g, t);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA != null ? oldAA : RenderingHints.VALUE_ANTIALIAS_OFF);
        if (oldHint != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
    }

    private static void drawSkyLife(Graphics2D g, double t) {
        MenuFx.glow(g, MOON_X, MOON_Y, 44, 44, new Color(150, 190, 240), (int) (30 + 10 * Math.sin(t * 0.012)));   // the moon's glow breathes slowly
        for (int i = 0; i < 16; i++) {                                                                      // stars twinkle
            double sx = 60 + (i * 53.3 % 220), sy = 8 + (i * 29.7 % 62);
            if (Math.hypot(sx - MOON_X, sy - MOON_Y) < 30) continue;
            double tw = 0.5 + 0.5 * Math.sin(t * 0.018 + i * 2.3);
            g.setColor(new Color(235, 245, 255, (int) (40 + 150 * tw)));
            g.fill(new Rectangle2D.Double(sx, sy, 0.9, 0.9));
        }
    }

    /** Cold fog sliding slowly through the trees and over the floor of the cave. */
    private static void drawFog(Graphics2D g, double t) {
        for (int k = 0; k < 4; k++) {
            double x = ((t * (0.045 + k * 0.02) + k * 130) % 460) - 110;
            MenuFx.glow(g, x + 70, 104 + k * 5, 100, 12, new Color(130, 170, 210), 22 + k * 3);
        }
        for (int k = 0; k < 2; k++) {
            double x = ((t * (0.03 + k * 0.015) + k * 190) % 480) - 120;
            MenuFx.glow(g, x + 80, 128 + k * 14, 120, 10, new Color(90, 130, 175), 18);
        }
    }

    /** A tiny fire in the ash between the logs: it flickers, lights the stone and the cave floor, and lets a few sparks rise. */
    private static void drawFire(Graphics2D g, double t) {
        double f = 0.7 + 0.18 * Math.sin(t * 0.17) + 0.12 * Math.sin(t * 0.39 + 1) + 0.06 * Math.sin(t * 0.83);
        MenuFx.glow(g, FIRE_X, FIRE_Y - 2, 36, 18, new Color(255, 150, 60), (int) (70 * f));
        MenuFx.glow(g, FIRE_X, FIRE_Y - 3, 14, 10, new Color(255, 200, 110), (int) (110 * f));
        Path2D.Double flame = new Path2D.Double();
        double h = 6 + 3 * f, sway = Math.sin(t * 0.21) * 0.9;
        flame.moveTo(FIRE_X - 2.4, FIRE_Y);
        flame.quadTo(FIRE_X - 2.8 + sway * 0.4, FIRE_Y - h * 0.6, FIRE_X + sway, FIRE_Y - h);
        flame.quadTo(FIRE_X + 2.8 + sway * 0.4, FIRE_Y - h * 0.6, FIRE_X + 2.4, FIRE_Y);
        flame.closePath();
        g.setColor(new Color(255, 120, 40, 235));
        g.fill(flame);
        Path2D.Double inner = new Path2D.Double();
        inner.moveTo(FIRE_X - 1.2, FIRE_Y);
        inner.quadTo(FIRE_X - 1.3 + sway * 0.3, FIRE_Y - h * 0.4, FIRE_X + sway * 0.8, FIRE_Y - h * 0.62);
        inner.quadTo(FIRE_X + 1.3 + sway * 0.3, FIRE_Y - h * 0.4, FIRE_X + 1.2, FIRE_Y);
        inner.closePath();
        g.setColor(new Color(255, 226, 150, 245));
        g.fill(inner);
        for (int i = 0; i < 7; i++) {                                                                       // embers
            double life = (t * 0.012 + i * 0.143) % 1.0, x = FIRE_X + Math.sin(i * 2.1 + t * 0.02) * 4 * life, y = FIRE_Y - 3 - life * 28;
            g.setColor(new Color(255, 170 - (int) (life * 80), 80, (int) (230 * (1 - life))));
            g.fill(new Rectangle2D.Double(x, y, 0.9, 0.9));
        }
    }

    /** The lantern swings a little on its hook and its light wavers. */
    private static void drawLantern(Graphics2D g, double t) {
        double swing = Math.sin(t * 0.017) * 0.045 + Math.sin(t * 0.041) * 0.012;
        AffineTransform old = g.getTransform();
        g.translate(LANTERN_X, LANTERN_Y - 12);
        g.rotate(swing);
        g.setColor(new Color(40, 54, 70));
        g.fill(new Rectangle2D.Double(-0.4, 0, 0.8, 7));                                                    // chain
        g.setColor(new Color(34, 46, 60));
        g.fill(new Rectangle2D.Double(-3, 7, 6, 1));
        double fl = 0.75 + 0.15 * Math.sin(t * 0.09) + 0.1 * Math.sin(t * 0.23);
        g.setColor(new Color(255, 214, 130, (int) (200 * fl)));
        g.fill(new Rectangle2D.Double(-2.2, 8, 4.4, 6));
        g.setColor(new Color(255, 244, 200, (int) (230 * fl)));
        g.fill(new Rectangle2D.Double(-1, 9, 2, 4));
        g.setColor(new Color(34, 46, 60));
        g.fill(new Rectangle2D.Double(-3, 14, 6, 1));
        g.setTransform(old);
        double lx = LANTERN_X + Math.sin(swing) * 12, ly = LANTERN_Y - 12 + Math.cos(swing) * 12;
        MenuFx.glow(g, lx, ly, 26, 26, new Color(255, 200, 110), (int) (56 * fl));
    }

    /** Far in the forest, two tiny red eyes open and close, very rarely. */
    private static void drawEyes(Graphics2D g, double t) {
        double cyc = (t + 400) % 1500;
        if (cyc > 420) return;
        double fade = Math.min(1.0, Math.min(cyc / 60.0, (420 - cyc) / 60.0));
        boolean blink = (cyc > 200 && cyc < 208);
        if (blink) return;
        MenuFx.glow(g, 206, 99, 9, 5, new Color(255, 30, 24), (int) (60 * fade));
        g.setColor(new Color(255, 60, 40, (int) (255 * fade)));
        g.fill(new Rectangle2D.Double(203.4, 98.6, 1.8, 0.9));
        g.fill(new Rectangle2D.Double(207.0, 98.6, 1.8, 0.9));
    }

    /** Fine snow drifting down through the opening (it only falls inside the cave mouth). */
    private static void drawSnow(Graphics2D g, double t) {
        for (int i = 0; i < 70; i++) {
            double speed = 0.12 + (i % 5) * 0.04;
            double x = (i * 37.7 + Math.sin(t * 0.01 + i) * 6 + t * 0.03 * ((i % 3) - 1)) % 330, y = (i * 23.9 + t * speed) % 150 + 4;
            if (x < 50 || x > 270 || y > 112) continue;
            double a = 0.35 + 0.65 * Math.abs(Math.sin(t * 0.02 + i));
            g.setColor(new Color(225, 238, 255, (int) (110 * a)));
            double s = i % 7 == 0 ? 1.3 : 0.8;
            g.fill(new Rectangle2D.Double(x, y, s, s));
        }
    }

    private static void drawSparkles(Graphics2D g, double t) {
        double[][] spots = { { 212, 101, 0 }, { 66, 79, 1.7 }, { 252, 66, 3.4 } };                          // ice catching the moonlight
        for (double[] s : spots) {
            double tw = Math.max(0, Math.sin(t * 0.03 + s[2]));
            tw *= tw;
            if (tw < 0.05) continue;
            g.setColor(new Color(235, 248, 255, (int) (240 * tw)));
            g.fill(new Rectangle2D.Double(s[0] - 0.5, s[1] - 3 * tw, 1, 6 * tw));
            g.fill(new Rectangle2D.Double(s[0] - 3 * tw, s[1] - 0.5, 6 * tw, 1));
            MenuFx.glow(g, s[0], s[1], 6, 6, new Color(200, 235, 255), (int) (70 * tw));
        }
    }
}

package sugilanon.menu;

import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/**
 * The big SUGILANON logo, carved from an old tree: bark with cracks and ridges, moss on top, glowing veins of sap running inside the letters,
 * vines with leaves winding over the word and aerial roots (like the balete) hanging below, with a drop of dark sap falling now and then.
 * The picture is painted once, in whole pixels (the first time it is needed) and then reused, so it is always sharp.
 */
public final class MenuTitle {
    private static final String TEXT = "SUGILANON";
    private static final int SCALE = 3, GAP = 3, PAD = 6, DRIP_ROOM = 38;
    private static final int GW = MenuFont.GLYPH_W + 1, GH = MenuFont.GLYPH_H + 1;   // bold letters are one square wider and taller

    private static BufferedImage image;
    private static int[] dripX, dripY;          // the tips of the hanging roots, where the drops come off (picture coordinates)

    private MenuTitle() { }

    private static int hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h ^= h >>> 13; h *= 0x5bd1e995;
        return (h ^ (h >>> 15)) & 0x7fffffff;
    }

    private static int mix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /**
     * A fat version of a letter: upright strokes become two squares wide and long horizontal bars become
     * two squares thick (like the chunky logo you copied), while the openings of the letters stay open.
     */
    private static boolean[][] bold(char ch) {
        String[] g = ch == 'G' ? new String[] { ".###.", "#...#", "#....", "#..##", "#...#", "#...#", ".###." } : MenuFont.glyph(ch);
        boolean[][] out = new boolean[GH][GW];
        for (int r = 0; r < MenuFont.GLYPH_H; r++) {
            for (int c = 0; c < MenuFont.GLYPH_W; c++)
                if (g[r].charAt(c) == '#') { out[r][c] = true; out[r][c + 1] = true; }
            int c = 0;
            while (c < MenuFont.GLYPH_W) {                                    // find the horizontal bars of this row
                if (g[r].charAt(c) != '#') { c++; continue; }
                int start = c;
                while (c < MenuFont.GLYPH_W && g[r].charAt(c) == '#') c++;
                if (c - start >= 3) for (int k = start; k <= c; k++) out[r + 1][k] = true;
            }
        }
        return out;
    }

    public static int getWidth() { build(); return image.getWidth(); }
    public static int getHeight() { build(); return image.getHeight(); }

    private static final int INK = 0xFF0E0A08;
    private static boolean[][] solidLetters;      // which pixels are wood (for the light that sweeps over the letters)
    private static int[] veinX, veinY;          // every pixel of the glowing veins, in the order of their path (for the travelling light)

    /** One glowing vein: a path that climbs inside a letter, sometimes branching. */
    private static void walk(int x, int y, int steps, boolean[][] mask, boolean[][] vein, java.util.List<int[]> list, java.util.Random r, int depth) {
        for (int k = 0; k < steps; k++) {
            if (y < 1 || y >= mask.length - 1 || x < 1 || x >= mask[0].length - 1 || !mask[y][x]) return;
            if (!vein[y][x]) { vein[y][x] = true; list.add(new int[] { x, y }); }
            int m = r.nextInt(10);
            y--;
            if (m < 3) x--; else if (m < 6) x++;
            if (m == 9) { y += 2; x += r.nextBoolean() ? 1 : -1; }                  // now and then it wanders sideways
            if (depth < 2 && r.nextInt(8) == 0) walk(x, y, steps / 2, mask, vein, list, r, depth + 1);
        }
    }

    /** A little pixel leaf centred at (x, y); up = leaning up. */
    private static void leaf(PixelCanvas c, int x, int y, boolean up) {
        int d = up ? -1 : 1;
        c.px(x, y, 0xFF3E7A34); c.px(x + 1, y, 0xFF5CA044); c.px(x + 2, y, 0xFF3E7A34);
        c.px(x + 1, y + d, 0xFF7CC058); c.px(x + 2, y + d, 0xFF4E9040);
        c.px(x + 3, y + d, 0xFF3E7A34);
        c.px(x + 2, y + 2 * d, 0xFF5CA044);
    }

    private static synchronized void build() {
        if (image != null) return;
        int advance = GW * SCALE + GAP;
        int w = PAD * 2 + TEXT.length() * advance - GAP + 6;
        int h = PAD + GH * SCALE + DRIP_ROOM + 4;
        boolean[][] mask = new boolean[h][w];
        for (int i = 0; i < TEXT.length(); i++) {
            boolean[][] glyph = bold(TEXT.charAt(i));
            for (int r = 0; r < GH; r++)
                for (int c = 0; c < GW; c++)
                    if (glyph[r][c])
                        for (int dy = 0; dy < SCALE; dy++)
                            for (int dx = 0; dx < SCALE; dx++)
                                mask[PAD + r * SCALE + dy][PAD + i * advance + c * SCALE + dx] = true;
        }
        int top = PAD, bottom = PAD + GH * SCALE;

        // ---- glowing veins inside the letters (sap running through old wood)
        boolean[][] vein = new boolean[h][w], glow = new boolean[h][w];
        java.util.List<int[]> veinList = new java.util.ArrayList<>();
        java.util.Random rnd = new java.util.Random(11);
        for (int i = 0; i < TEXT.length(); i++) {
            int x0 = PAD + i * advance;
            for (int k = 0; k < (i % 2 == 0 ? 1 : 2); k++) {
                int sx = x0 + 3 + rnd.nextInt(GW * SCALE - 6), sy = bottom - 2;
                while (sy > top && !mask[sy][sx]) sy--;
                walk(sx, sy, 7 + rnd.nextInt(8), mask, vein, veinList, rnd, 0);
            }
        }
        for (int y = 1; y < h - 1; y++) for (int x = 1; x < w - 1; x++)
            if (!vein[y][x] && (vein[y - 1][x] || vein[y + 1][x] || vein[y][x - 1] || vein[y][x + 1])) glow[y][x] = true;

        // ---- the depth: the letters are thick carved logs, so a dark side face runs down and to the right of every letter
        boolean[][] side = new boolean[h][w];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            if (mask[y][x]) continue;
            for (int k = 1; k <= 3 && !side[y][x]; k++) if (y - k >= 0 && x - k >= 0 && mask[y - k][x - k]) side[y][x] = true;
        }
        solidLetters = mask;

        // ---- the bark
        PixelCanvas body = new PixelCanvas(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (side[y][x]) {                                                   // the carved side: darker the deeper it goes
                    int depth = 1;
                    while (depth < 3 && !(y - depth >= 0 && x - depth >= 0 && mask[y - depth][x - depth])) depth++;
                    int c = depth == 1 ? 0xFF5A3418 : depth == 2 ? 0xFF3C220F : 0xFF24130A;
                    if (hash(x, y / 2) % 100 < 14) c = mix(c, 0xFF120A05, 0.5);
                    body.px(x, y, c);
                    continue;
                }
                if (!mask[y][x]) continue;
                double v = (y - top) / (double) (bottom - top);
                int c = mix(0xFFB57C46, 0xFF5A361E, v * 0.95);                     // warm light at the top, deep brown at the foot
                int streak = hash(x, (y + (x % 7) * 3) / 6) % 100;                  // long vertical cracks and ridges, like bark
                if (streak < 16) c = mix(c, 0xFF2C170A, 0.55);
                else if (streak > 90) c = mix(c, 0xFFD6A262, 0.4);
                if (hash(x / 3, y / 5) % 100 < 4) c = mix(c, 0xFF2E190C, 0.45);     // darker knots
                boolean top1 = !mask[y - 1][x], top2 = !mask[y - 2][x], left1 = !mask[y][x - 1], left2 = !mask[y][x - 2];
                boolean darkEdge = !mask[y + 1][x] || !mask[y][x + 1];
                if (top1 || left1) c = 0xFFF0C888;                                  // bright rim light (the moon from the upper left)
                else if (top2 || left2) c = mix(c, 0xFFDCAE70, 0.6);
                else if (darkEdge) c = 0xFF2A160C;
                boolean upperEdge = !mask[y - 1][x] || !mask[y - 2][x] || !mask[y - 3][x];
                if (upperEdge && !top1 && hash(x / 2, y / 2) % 100 < 34) c = hash(x, y) % 3 == 0 ? 0xFF8CBC50 : 0xFF5E8E3A;     // moss patches on top
                else if (left1 && hash(x, y / 3) % 100 < 22) c = 0xFF5E8E3A;
                if (vein[y][x]) c = 0xFFA8FFE8;
                else if (glow[y][x]) c = mix(c, 0xFF2FD0B0, 0.4);
                body.px(x, y, c);
            }
        }
        body.outline(INK);

        // ---- aerial roots hanging from the letters (like a balete): they replace dripping blood
        PixelCanvas roots = new PixelCanvas(w, h);
        int[] rx = { PAD + 6, PAD + advance + 9, PAD + 2 * advance + 5, PAD + 3 * advance + 10, PAD + 4 * advance + 6, PAD + 5 * advance + 12, PAD + 6 * advance + 8, PAD + 7 * advance + 14, PAD + 8 * advance + 7 };
        int[] rlen = { 16, 30, 12, 22, 34, 14, 26, 18, 28 };
        dripX = new int[rx.length];
        dripY = new int[rx.length];
        for (int i = 0; i < rx.length; i++) {
            int y0 = bottom - 3;
            for (int t = 0; t < rlen[i] + 3; t++) {
                int x = rx[i] + (int) Math.round(Math.sin(t * 0.32 + i * 1.7) * 1.4);
                int th = t < rlen[i] * 0.45 ? 3 : t < rlen[i] * 0.8 ? 2 : 1;
                for (int k = 0; k < th; k++) {
                    int px = x - th / 2 + k;
                    roots.px(px, y0 + t, k == 0 ? 0xFFA8764A : k == th - 1 && th > 1 ? 0xFF58361E : 0xFF7E5232);
                }
                if (t > 4 && t % 9 == 0) { roots.px(x + 2, y0 + t, 0xFF7E5232); roots.px(x + 3, y0 + t + 1, 0xFF58361E); }    // root hairs
                if (t > 6 && t % 11 == 5) { roots.px(x - 2, y0 + t, 0xFF7E5232); roots.px(x - 3, y0 + t + 1, 0xFF58361E); }
            }
            dripX[i] = rx[i];
            dripY[i] = y0 + rlen[i] + 3;
        }
        roots.outline(INK);

        // ---- vines winding over the top and bottom of the word, with leaves
        PixelCanvas vines = new PixelCanvas(w, h);
        for (int pass = 0; pass < 2; pass++) {
            int base = pass == 0 ? top - 5 : bottom + 3;
            double ph = pass * 2.3;
            int leafAt = 6;
            for (int x = 3; x < w - 3; x++) {
                int y = base + (int) Math.round(2.6 * Math.sin(x * 0.075 + ph) + 1.6 * Math.sin(x * 0.21 + ph * 2));
                vines.px(x, y, 0xFF5CA044);
                vines.px(x, y + 1, 0xFF2F6A2C);
                if (x >= leafAt) { leaf(vines, x, y + (((x / 17) & 1) == 0 ? -1 : 2), ((x / 17) & 1) == 0); leafAt = x + 13 + hash(x, pass) % 6; }
            }
        }
        for (int i = 0; i < 3; i++) {                                                                 // hanging vines
            int vx = PAD + (1 + i * 3) * advance + 15, len = 14 + 5 * i;
            for (int t = 0; t < len; t++) {
                int x = vx + (int) Math.round(Math.sin(t * 0.4 + i) * 1.2);
                vines.px(x, bottom - 2 + t, 0xFF5CA044); vines.px(x + 1, bottom - 2 + t, 0xFF2F6A2C);
                if (t % 7 == 4) leaf(vines, x + 1, bottom - 2 + t, t % 14 < 7);
            }
        }
        vines.outline(0xFF0C1A0E);
        for (int x = 20; x < w - 12; x += 34 + hash(x, 5) % 14) {                                   // sampaguita blossoms on the lower vine
            int y = bottom + 3 + (int) Math.round(2.6 * Math.sin(x * 0.075 + 2.3) + 1.6 * Math.sin(x * 0.21 + 4.6)) - 2;
            int[][] petals = { { 0, -2 }, { 2, 0 }, { 0, 2 }, { -2, 0 }, { 1, -1 }, { 1, 1 }, { -1, 1 }, { -1, -1 } };
            for (int[] pt : petals) vines.px(x + pt[0], y + pt[1], 0xFFF6F2E4);
            vines.px(x, y, 0xFFF2C84A);
        }

        // ---- put it all together with a soft shadow behind
        PixelCanvas art = new PixelCanvas(w, h);
        art.paste(roots, 0, 0);
        art.paste(body, 0, 0);
        art.paste(vines, 0, 0);
        PixelCanvas out = new PixelCanvas(w, h);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                if (!art.solid(x, y) && art.solid(x - 2, y - 2)) out.px(x, y, 0xAA031014);
        out.paste(art, 0, 0);
        image = out.toImage();
        veinX = new int[veinList.size()];
        veinY = new int[veinList.size()];
        for (int i = 0; i < veinList.size(); i++) { veinX[i] = veinList.get(i)[0]; veinY[i] = veinList.get(i)[1]; }
    }

    /** Draws the logo with its top-left corner at (x, y) (game units; one picture pixel = one unit, so it is always crisp). */
    public static void draw(Graphics2D g, double x, double y, long tick) {
        build();
        int ix = (int) Math.round(x), iy = (int) Math.round(y);
        g.drawImage(image, ix, iy, null);
        double pulse = 0.65 + 0.35 * Math.sin(tick * 0.045);
        for (int i = 0; i < veinX.length; i++) {                      // the veins glow: a soft halo, and a light that travels along them like sap
            g.setColor(new Color(60, 255, 210, (int) (9 * pulse)));
            g.fill(new Rectangle2D.Double(ix + veinX[i] - 2, iy + veinY[i] - 2, 5, 5));
            g.setColor(new Color(90, 255, 220, (int) (15 * pulse)));
            g.fill(new Rectangle2D.Double(ix + veinX[i] - 1, iy + veinY[i] - 1, 3, 3));
            double wave = Math.sin(i * 0.33 - tick * 0.11);
            if (wave > 0.86) {
                g.setColor(new Color(236, 255, 250, (int) (150 + 100 * (wave - 0.86) / 0.14)));
                g.fill(new Rectangle2D.Double(ix + veinX[i], iy + veinY[i], 1, 1));
            }
        }
        int period = 420, ph = (int) (tick % period);                  // every 7 seconds a band of moonlight sweeps over the letters
        if (ph < 120) {
            double bx = ph / 120.0 * (image.getWidth() + 60) - 30;
            for (int sy = 0; sy < solidLetters.length; sy++) for (int sx = (int) Math.max(0, bx - sy * 0.5 - 4); sx < Math.min(solidLetters[0].length, bx - sy * 0.5 + 4); sx++) {
                if (!solidLetters[sy][sx]) continue;
                double d = Math.abs(sx - (bx - sy * 0.5)) / 4.0;
                g.setColor(new Color(255, 244, 214, Math.max(0, (int) (84 * (1 - d)))));
                g.fill(new Rectangle2D.Double(ix + sx, iy + sy, 1, 1));
            }
        }
        for (int i = 0; i < 7; i++) {                                  // fireflies keeping the word company
            double fx = 14 + ((i * 97) % (image.getWidth() - 28)) + Math.sin(tick * 0.02 + i * 2.1) * 9;
            double fy = 6 + (i * 13) % 50 + Math.cos(tick * 0.027 + i * 1.3) * 6;
            double tw = 0.4 + 0.6 * Math.max(0, Math.sin(tick * 0.06 + i * 1.9));
            g.setColor(new Color(220, 255, 140, (int) (50 * tw)));
            g.fill(new Rectangle2D.Double(ix + fx - 1, iy + fy - 1, 3, 3));
            g.setColor(new Color(250, 255, 190, (int) (230 * tw)));
            g.fill(new Rectangle2D.Double(ix + fx, iy + fy, 1, 1));
        }
        for (int i = 0; i < dripX.length; i++) {                      // a dark red drop of sap falls from a root tip now and then
            double phase = (tick * 0.55 + i * 47) % 150;
            if (phase > 44) continue;
            double fall = phase * 0.9 + phase * phase * 0.012;
            int alpha = (int) Math.max(0, 255 - phase * 5);
            g.setColor(new Color(176, 24, 34, alpha));
            g.fill(new Rectangle2D.Double(ix + dripX[i] - 0.5, iy + dripY[i] + fall, 1, 2));
        }
    }
}

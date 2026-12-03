package sugilanon.scenery;

import sugilanon.world.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

/**
 * The ENCHANTED FOREST (themes 0 and 1: the tutorial and the golden forest at dusk).
 * Inspired by lush storybook jungles: giant ancient mossy trees with huge roots, misty layers of far-away trunks,
 * shafts of golden light, a waterfall in the haze, ferns, hanging vines and dark leaves framing the picture.
 * Uses the small drawing helpers of {@link Scenery}.
 */
final class ForestScenery {
    private ForestScenery() { }

    private static Color c(int r, int g, int b) { return Scenery.c(r, g, b); }

    /** Palette per theme (0 = bright morning forest, 1 = golden dusk forest). */
    private static final Color[] HAZE   = { c(226, 242, 196), c(250, 226, 160) };
    private static final Color[] TRUNK  = { c(104, 90, 66),   c(96, 72, 52) };
    private static final Color[] TRUNKD = { c(58, 52, 40),    c(52, 40, 32) };
    private static final Color[] LEAF   = { c(40, 106, 66),   c(54, 100, 56) };
    private static final Color[] LEAFL  = { c(122, 192, 96),  c(176, 190, 80) };
    private static final Color[] MOSS   = { c(110, 182, 78),  c(150, 172, 66) };
    private static final Color[] RAYS   = { c(255, 250, 190), c(255, 224, 140) };

    // ================================================================== the misty far background
    static void paintSky(Graphics2D g, int th, int vw, int vh) {
        Color haze = HAZE[th];
        Scenery.halo(g, vw * 0.8, -8, 46, RAYS[th], 5, 9);                                    // the sun glowing through the canopy
        for (int layer = 0; layer < 2; layer++) {                                             // two layers of giant trunks fading into the mist
            double fade = layer == 0 ? 0.16 : 0.30;
            int n = layer == 0 ? 6 : 4;
            for (int k = 0; k < n; k++) {
                double x = vw * ((k + 0.3 + 0.4 * Scenery.rnd(k, layer, 81)) / n), tw = (layer == 0 ? 11 : 17) + Scenery.rnd(k, layer, 82) * 9;
                Color tc = Scenery.mix(haze, TRUNK[th], fade), cc = Scenery.mix(haze, LEAF[th], fade + 0.06);
                Scenery.poly(g, tc, x - tw * 1.5, vh * 0.8, x - tw * 0.55, 20, x - tw * 0.5, -4, x + tw * 0.5, -4, x + tw * 0.65, 20, x + tw * 1.6, vh * 0.8);
                for (int b = 0; b < 5; b++) Scenery.ell(g, cc, x + (b - 2) * tw * 1.1, 6 + (b % 2) * 6, tw * 1.9, 11 + (b % 3) * 4);   // canopy
            }
        }
        double wx = vw * 0.84;                                                                // a cliff with a waterfall in the haze
        Scenery.poly(g, Scenery.mix(haze, c(70, 100, 80), 0.32), wx - 36, vh * 0.78, wx - 30, 54, wx - 12, 36, wx + 22, 40, wx + 40, 62, wx + 46, vh * 0.78);
        Scenery.poly(g, Scenery.mix(haze, c(40, 70, 56), 0.4), wx + 10, 40, wx + 22, 40, wx + 40, 62, wx + 46, vh * 0.78, wx + 18, vh * 0.78);
        Scenery.rect(g, Scenery.alpha(c(236, 250, 255), 220), wx - 5, 40, 8, vh * 0.78 - 40);
        Scenery.rect(g, Scenery.alpha(c(255, 255, 255), 200), wx - 3, 42, 2, vh * 0.78 - 44);
        Scenery.ell(g, Scenery.alpha(c(255, 255, 255), 110), wx - 1, vh * 0.78, 18, 6);
        for (int k = 0; k < 5; k++) Scenery.ell(g, Scenery.alpha(haze, 70), vw * (0.1 + 0.2 * k), vh * 0.72 + (k % 2) * 8, vw * 0.3, 10);   // low mist
    }

    // ================================================================== things on the two hill layers
    /** layer 0: far trees standing on the ridge; layer 1: bushes and ferns. */
    static void hillExtras(Graphics2D g, int th, int layer, double[] xs, double[] ys, int n, Color hill) {
        for (int i = 2; i < n - 3; i++) {
            if (layer == 0 && i % 9 == 4) {
                double tx = xs[i], base = ys[i] + 4, h = 34 + Scenery.rnd(i, 1, 83) * 22, tw = 3.4 + Scenery.rnd(i, 2, 83) * 2;
                Color tc = Scenery.mix(hill, TRUNKD[th], 0.4), cc = Scenery.mix(hill, LEAF[th], 0.45);
                Scenery.poly(g, tc, tx - tw * 1.4, base, tx - tw * 0.5, base - h, tx + tw * 0.5, base - h, tx + tw * 1.5, base);
                for (int b = 0; b < 4; b++) Scenery.ell(g, cc, tx + (b - 1.5) * 7, base - h - 2 + (b % 2) * 4, 9, 6);
            } else if (layer == 1 && i % 3 == 0) {
                double bx = xs[i], by = ys[i] + 3;
                Scenery.ell(g, Scenery.mix(hill, LEAF[th], 0.5), bx, by, 6 + Scenery.rnd(i, 3, 84) * 4, 3.6);
                Scenery.ell(g, Scenery.mix(hill, LEAFL[th], 0.5), bx - 1.5, by - 1.2, 3.6, 1.8);
            }
        }
    }

    // ================================================================== props in front of the hills
    static void paintProp(Graphics2D g, int th, double bx, double ground, int idx) {
        switch (idx % 7) {
            case 0: case 3: giantTree(g, th, bx, ground, idx); break;
            case 1: fern(g, th, bx, ground, idx, 9); break;
            case 2: case 5: slimTree(g, th, bx, ground, idx); break;
            case 4: mossRock(g, th, bx, ground, idx); break;
            default: fern(g, th, bx, ground, idx, 6); flowers(g, th, bx + 10, ground, idx);
        }
    }

    private static void giantTree(Graphics2D g, int th, double bx, double ground, int idx) {
        double tw = 22 + Scenery.rnd(idx, 1, 85) * 12;
        Color dark = TRUNKD[th], mid = TRUNK[th], lit = Scenery.mix(TRUNK[th], c(255, 244, 200), 0.28);
        // trunk with flared roots
        Scenery.poly(g, dark, bx - tw * 1.9, ground, bx - tw * 0.8, ground - 20, bx - tw * 0.55, 6, bx + tw * 0.55, 6, bx + tw * 0.85, ground - 20, bx + tw * 2.0, ground);
        Scenery.poly(g, mid, bx - tw * 1.9, ground, bx - tw * 0.8, ground - 20, bx - tw * 0.55, 6, bx - tw * 0.05, 6, bx - tw * 0.1, ground - 16, bx - tw * 0.7, ground);
        Scenery.poly(g, lit, bx - tw * 0.55, 6, bx - tw * 0.3, 6, bx - tw * 0.35, ground - 30, bx - tw * 0.75, ground - 22);
        for (int k = 0; k < 7; k++) {                                                          // bark grooves
            double x = bx - tw * 0.5 + k * tw / 6.5;
            Scenery.line(g, Scenery.alpha(c(20, 16, 12), 120), x, 10 + Scenery.rnd(k, idx, 86) * 30, x + (k - 3) * 0.6, ground - 14, 0.9);
        }
        for (int k = 0; k < 4; k++) {                                                          // huge roots crawling over the ground
            double s = k < 2 ? -1 : 1, rl = tw * (1.6 + 0.5 * (k % 2));
            Scenery.line(g, dark, bx + s * tw * 0.6, ground - 6, bx + s * rl, ground + 1, 5);
            Scenery.line(g, mid, bx + s * tw * 0.6, ground - 8, bx + s * rl * 0.9, ground - 1, 2.2);
            Scenery.ell(g, MOSS[th], bx + s * rl * 0.55, ground - 2.6, rl * 0.28, 2.2);        // moss on the roots
        }
        for (int k = 0; k < 6; k++) {                                                          // patches of moss clinging to the bark
            double mx = bx - tw * 0.45 + Scenery.rnd(k, idx, 92) * tw * 0.9, my = ground - 18 - k * 9;
            Scenery.ell(g, Scenery.alpha(MOSS[th], 150), mx, my, 2.6 + Scenery.rnd(k, idx, 93) * 3, 1.8);
            Scenery.ell(g, Scenery.alpha(LEAFL[th], 120), mx - 0.6, my - 0.6, 1.6, 0.8);
        }
        for (int b = 0; b < 7; b++) {                                                          // dense canopy
            double cx = bx + (b - 3) * tw * 0.9, cy = 8 + (b % 3) * 5;
            Scenery.ell(g, LEAF[th], cx, cy, tw * 1.5, 16);
            Scenery.ell(g, Scenery.mix(LEAF[th], LEAFL[th], 0.5), cx - tw * 0.3, cy - 4, tw * 0.9, 7);
        }
        for (int k = 0; k < 9; k++) {                                                          // hanging vines
            double vx = bx - tw * 2.2 + k * tw * 0.55, len = 20 + Scenery.rnd(k, idx, 87) * 60;
            Scenery.line(g, Scenery.alpha(LEAF[th], 230), vx, 14, vx + Math.sin(k) * 1.6, 14 + len, 0.8);
            Scenery.ell(g, LEAFL[th], vx + Math.sin(k) * 1.6, 14 + len, 1.4, 1.8);
        }
    }

    private static void slimTree(Graphics2D g, int th, double bx, double ground, int idx) {
        double tw = 8 + Scenery.rnd(idx, 2, 88) * 5, top = 24 + Scenery.rnd(idx, 3, 88) * 24;
        Scenery.poly(g, TRUNKD[th], bx - tw * 1.5, ground, bx - tw * 0.5, top, bx + tw * 0.5, top, bx + tw * 1.6, ground);
        Scenery.poly(g, TRUNK[th], bx - tw * 1.5, ground, bx - tw * 0.5, top, bx - tw * 0.1, top, bx - tw * 0.4, ground);
        Scenery.line(g, TRUNKD[th], bx, top + 22, bx - tw * 3, top + 8, 2.4); Scenery.line(g, TRUNKD[th], bx, top + 30, bx + tw * 3.2, top + 12, 2.4);
        for (int b = 0; b < 5; b++) {
            double cx = bx + (b - 2) * tw * 1.6, cy = top - 2 + (b % 2) * 6;
            Scenery.ell(g, LEAF[th], cx, cy, tw * 2.5, 12);
            Scenery.ell(g, Scenery.mix(LEAF[th], LEAFL[th], 0.55), cx - 2, cy - 3, tw * 1.5, 5);
        }
        Scenery.ell(g, MOSS[th], bx - tw * 0.2, ground - 8, tw * 0.7, 4);
        for (int k = 0; k < 3; k++) {                                                          // little mushrooms at the roots
            double mx = bx + tw * (1.2 + k * 0.9);
            Scenery.rect(g, c(240, 232, 214), mx - 0.5, ground - 3, 1, 3);
            Scenery.ell(g, k % 2 == 0 ? c(236, 90, 80) : c(250, 190, 90), mx, ground - 3.4, 2.2, 1.5);
        }
    }

    private static void fern(Graphics2D g, int th, double bx, double ground, int idx, int fronds) {
        for (int k = 0; k < fronds; k++) {
            double a = -Math.PI * (0.12 + 0.76 * k / (fronds - 1.0)), len = 13 + Scenery.rnd(k, idx, 89) * 12;
            double px = bx, py = ground;
            Color col = k % 2 == 0 ? LEAF[th] : Scenery.mix(LEAF[th], LEAFL[th], 0.55);
            for (int seg = 0; seg < 5; seg++) {
                double nx = px + Math.cos(a) * len / 5, ny = py + Math.sin(a) * len / 5 + seg * 0.5;
                Scenery.line(g, col, px, py, nx, ny, 1.6 - seg * 0.2);
                Scenery.line(g, Scenery.mix(col, Color.WHITE, 0.2), px, py - 0.4, nx, ny - 0.4, 0.5);
                px = nx; py = ny; a += 0.09;
            }
        }
        Scenery.ell(g, LEAF[th], bx, ground, 7, 2.4);
    }

    private static void flowers(Graphics2D g, int th, double bx, double ground, int idx) {
        for (int k = 0; k < 4; k++) {
            double fx = bx + k * 4 - 6, h = 5 + Scenery.rnd(k, idx, 90) * 6;
            Color fc = new Color[] { c(255, 255, 240), c(255, 224, 110), c(190, 220, 255), c(255, 190, 220) }[(k + idx) % 4];
            Scenery.line(g, LEAF[th], fx, ground, fx + 0.4, ground - h, 0.7);
            Scenery.ell(g, fc, fx + 0.4, ground - h, 1.8, 1.8);
            Scenery.ell(g, c(255, 200, 80), fx + 0.4, ground - h, 0.7, 0.7);
        }
    }

    private static void mossRock(Graphics2D g, int th, double bx, double ground, int idx) {
        double w = 14 + Scenery.rnd(idx, 4, 91) * 10, h = 9 + Scenery.rnd(idx, 5, 91) * 8;
        Scenery.ell(g, c(66, 74, 70), bx, ground - h * 0.4, w, h);
        Scenery.ell(g, c(94, 104, 96), bx - w * 0.25, ground - h * 0.7, w * 0.6, h * 0.5);
        Scenery.ell(g, MOSS[th], bx, ground - h * 0.95, w * 0.85, h * 0.4);
        Scenery.ell(g, LEAFL[th], bx - w * 0.2, ground - h * 1.05, w * 0.4, h * 0.2);
        for (int k = 0; k < 7; k++) Scenery.line(g, LEAF[th], bx - w * 0.8 + k * w * 0.27, ground, bx - w * 0.8 + k * w * 0.27 + (k - 3) * 0.5, ground - 5 - (k % 3) * 2, 0.8);
    }

    // ================================================================== ground tiles
    /** Extra details on the earth of a solid tile: stones and roots. */
    static void tileDetail(Graphics2D g, int th, int cc, int r, double x, double y, Color base) {
        if (Scenery.rnd(cc, r, 201) < 0.3) {                                                  // an embedded stone
            double sx = x + 2 + Scenery.rnd(cc, r, 202) * 9, sy = y + 4 + Scenery.rnd(cc, r, 203) * 8, sw = 3 + Scenery.rnd(cc, r, 204) * 3;
            Scenery.ell(g, Scenery.mix(base, Color.BLACK, 0.45), sx, sy + 0.5, sw, sw * 0.7);
            Scenery.ell(g, Scenery.mix(c(120, 118, 108), base, 0.3), sx - 0.3, sy, sw * 0.8, sw * 0.55);
            Scenery.ell(g, Scenery.alpha(Color.WHITE, 60), sx - 0.8, sy - 0.8, sw * 0.4, sw * 0.2);
        }
        if (Scenery.rnd(cc, r, 205) < 0.34) {                                                 // a tree root winding through the soil
            double px = x + Scenery.rnd(cc, r, 206) * 12, py = y + 2;
            for (int s = 0; s < 3; s++) {
                double nx = px + (Scenery.rnd(cc, r, 207 + s) - 0.4) * 7, ny = py + 4.2;
                Scenery.line(g, Scenery.mix(base, Color.BLACK, 0.5), px, py, nx, ny, 2.0);
                Scenery.line(g, Scenery.mix(TRUNK[th], base, 0.4), px, py, nx, ny, 1.0);
                px = nx; py = ny;
            }
        }
    }

    /** The lush mossy top of a tile: thick moss with lumps, tall grass, ferns, clover and tiny flowers. */
    static void topDecor(Graphics2D g, int th, int cc, int r, double x, double y) {
        final int T = Level.TILE;
        Color moss = MOSS[th], mossDark = Scenery.mix(moss, Color.BLACK, 0.42), mossLit = Scenery.mix(moss, Color.WHITE, 0.28);
        g.setColor(mossDark); g.fill(new Rectangle2D.Double(x, y, T, 4.2));
        g.setColor(moss);     g.fill(new Rectangle2D.Double(x, y, T, 3.0));
        g.setColor(mossLit);  g.fill(new Rectangle2D.Double(x, y, T, 1.0));
        for (int k = 0; k < 4; k++) {                                                          // fat moss lumps hanging over the edge
            double mx = x + k * 4 + Scenery.rnd(cc, r, k + 210) * 2;
            g.setColor(k % 2 == 0 ? moss : mossDark);
            g.fill(new Ellipse2D.Double(mx, y + 2, 3.6, 2.6 + Scenery.rnd(cc, r, k + 220) * 2));
            g.setColor(mossLit); g.fill(new Rectangle2D.Double(mx + 0.4, y - 0.4, 2.4, 0.8));
        }
        for (int k = 0; k < 12; k++) {                                                         // tall grass blades
            double bx = x + k * 1.35 + Scenery.rnd(cc, r, k + 230) * 0.8, hgt = 2.4 + Scenery.rnd(cc, r, k + 240) * 3.8;
            g.setColor(k % 3 == 0 ? mossLit : k % 2 == 0 ? moss : LEAF[th]);
            g.fill(new Rectangle2D.Double(bx, y - hgt, 0.7, hgt + 0.6));
        }
        double roll = Scenery.rnd(cc, r, 250), fx = x + 2 + Scenery.rnd(cc, r, 251) * 11;
        if (roll < 0.22) {                                                                     // a little fern
            for (int k = 0; k < 5; k++) {
                double a = -Math.PI * (0.15 + 0.7 * k / 4.0);
                Scenery.line(g, k % 2 == 0 ? LEAF[th] : LEAFL[th], fx, y, fx + Math.cos(a) * 5.5, y + Math.sin(a) * 5.5, 0.9);
            }
        } else if (roll < 0.42) {                                                              // flowers
            Color fc = new Color[] { c(255, 255, 240), c(255, 222, 110), c(180, 214, 255), c(255, 186, 214) }[Scenery.hash(cc, r, 252) % 4];
            Scenery.line(g, LEAF[th], fx, y, fx + 0.3, y - 4.2, 0.6);
            Scenery.ell(g, fc, fx + 0.3, y - 4.6, 1.6, 1.6);
            Scenery.ell(g, c(255, 200, 80), fx + 0.3, y - 4.6, 0.6, 0.6);
        } else if (roll < 0.52) {                                                              // clover
            for (int k = 0; k < 3; k++) Scenery.ell(g, LEAFL[th], fx + k * 1.6 - 1.6, y - 1.0 - (k % 2) * 0.8, 1.2, 0.9);
        } else if (roll < 0.58) {                                                              // a speckled mushroom
            Scenery.rect(g, c(244, 236, 218), fx - 0.4, y - 2.2, 0.8, 2.2);
            Scenery.ell(g, c(226, 84, 76), fx, y - 2.6, 2, 1.4);
            Scenery.ell(g, Color.WHITE, fx - 0.6, y - 2.9, 0.4, 0.3);
        }
    }

    // ================================================================== animated light and leaves
    /** Wide shafts of golden light with drifting dust: drawn over the hills and trees, behind the ground. */
    static void drawRays(Graphics2D g, int th, double camX, int vw, int vh, long t) {
        Color ray = RAYS[th];
        for (int k = 0; k < 6; k++) {
            double pulse = 0.5 + 0.5 * Math.sin(t * 0.012 + k * 1.7);
            double tx = vw * (0.28 + 0.14 * k) - camX * 0.02 % 6, w = 10 + (k % 3) * 7;
            int a = (int) ((th == 0 ? 12 : 14) + 14 * pulse);
            for (int s = 0; s < 3; s++)
                Scenery.poly(g, Scenery.alpha(ray, a / (s + 1)), tx - w * (s + 1) * 0.5, 0, tx + w * (s + 1) * 0.5, 0, tx - 56 + w * (s + 1) * 0.7, vh * 0.92, tx - 56 - w * (s + 1) * 0.6, vh * 0.92);
        }
    }

    /** Dark leaves framing the picture: clusters in the top corners that sway gently. */
    static void drawForeground(Graphics2D g, int th, int vw, int vh, long t) {
        Color deep = Scenery.mix(LEAF[th], Color.BLACK, 0.72), mid = Scenery.mix(LEAF[th], Color.BLACK, 0.5);
        for (int side = 0; side < 2; side++) {
            double sx = side == 0 ? 0 : vw, dir = side == 0 ? 1 : -1;
            for (int k = 0; k < 9; k++) {
                double sway = Math.sin(t * 0.02 + k * 0.9 + side * 2) * 1.6;
                double x = sx + dir * (4 + k * 6.5) + sway, y = -2 + (k % 3) * 6 + Math.abs(Math.sin(k * 1.3)) * 9;
                Scenery.ell(g, Scenery.alpha(deep, 235), x, y, 14 - k * 0.7, 9 - k * 0.3);
                Scenery.ell(g, Scenery.alpha(mid, 200), x + dir * 3, y + 3, 9 - k * 0.5, 5);
            }
            for (int k = 0; k < 4; k++) {                                                      // a few long hanging leaves
                double x = sx + dir * (10 + k * 13), sway = Math.sin(t * 0.025 + k * 1.4 + side) * 2;
                Scenery.poly(g, Scenery.alpha(deep, 225), x - 3, 4, x + 3, 4, x + sway, 22 + (k % 2) * 10);
            }
        }
    }
}

package sugilanon.scenery;

import sugilanon.world.*;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Paints the SLOW-changing scenery of every area (sky, sun and moons, hills, trees and props, ground tiles).
 * These pictures are painted once when a level loads and then simply copied to the screen.
 * Animated things (clouds, flames, light beams...) live in SceneryEffects.
 */
public final class Scenery {
    private Scenery() { }

    // ================================================================== small helpers
    public static Color c(int r, int g, int b) { return new Color(r, g, b); }
    public static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a))); }
    public static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
    public static int hash(int a, int b, int k) {
        int h = a * 73856093 ^ b * 19349663 ^ k * 83492791;
        h ^= (h >>> 13);
        h *= 0x5bd1e995;
        return (h ^ (h >>> 15)) & 0x7fffffff;
    }
    public static double rnd(int a, int b, int k) { return (hash(a, b, k) % 10000) / 10000.0; }

    public static void ell(Graphics2D g, Color col, double cx, double cy, double rx, double ry) {
        g.setColor(col);
        g.fill(new Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2));
    }
    public static void rect(Graphics2D g, Color col, double x, double y, double w, double h) {
        g.setColor(col);
        g.fill(new Rectangle2D.Double(x, y, w, h));
    }
    public static void poly(Graphics2D g, Color col, double... p) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i + 1 < p.length; i += 2) path.lineTo(p[i], p[i + 1]);
        path.closePath();
        g.setColor(col);
        g.fill(path);
    }
    public static void line(Graphics2D g, Color col, double x0, double y0, double x1, double y1, double w) {
        g.setColor(col);
        g.setStroke(new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x0, y0, x1, y1));
        g.setStroke(new BasicStroke(1f));
    }
    public static void halo(Graphics2D g, double cx, double cy, double r, Color col, int baseAlpha, int rings) {
        for (int k = rings; k >= 1; k--) ell(g, alpha(col, baseAlpha + (rings - k) * 2), cx, cy, r + k * r * 0.35, r + k * r * 0.35);
    }

    // ================================================================== sky
    private static final Color[][] SKY = {
        { c(160, 208, 168), c(190, 228, 176), c(206, 232, 172), c(236, 246, 198) },     // 0 misty enchanted forest
        { c(138, 172, 146), c(188, 198, 140), c(214, 192, 118), c(250, 222, 150) },     // 1 golden forest dusk
        { c(84, 84, 196),  c(160, 112, 214), c(236, 156, 214), c(255, 206, 206) },     // 2 lavender fantasy
        { c(26, 24, 76),   c(98, 44, 108),   c(214, 88, 84),   c(255, 172, 70) },      // 3 sunset
        { c(4, 8, 22),     c(8, 18, 38),     c(16, 36, 54),    c(28, 56, 70) },        // 4 dark night
        { c(8, 2, 4),      c(52, 6, 10),     c(138, 22, 16),   c(222, 76, 28) },       // 5 hell
        { c(6, 4, 18),     c(32, 10, 42),    c(98, 22, 40),    c(214, 84, 36) },       // 6 tikbalang lair
        { c(4, 6, 14),     c(10, 16, 30),    c(20, 34, 54),    c(34, 62, 80) }         // 7 crystal cave
    };
    private static final Color[] HORIZON = { c(255, 240, 200), c(255, 236, 170), c(255, 210, 240), c(255, 150, 70), c(90, 150, 170), c(255, 70, 30), c(255, 110, 50), c(60, 120, 160) };

    public static void paintSky(Graphics2D g, int th, int vw, int vh) {
        Color[] st = SKY[th];
        for (int y = -4; y < vh + 4; y++) {
            double f = Math.pow(Math.max(0, Math.min(vh, y)) / (double) vh, 1.12);
            double pos = f * (st.length - 1);
            int i = Math.min((int) pos, st.length - 2);
            g.setColor(mix(st[i], st[i + 1], pos - i));
            g.fillRect(-4, y, vw + 8, 1);
        }
        switch (th) {
            case 0: case 1: ForestScenery.paintSky(g, th, vw, vh); break;
            case 2: aurora(g, vw);
                    halo(g, vw * 0.7, 34, 12, c(255, 200, 255), 7, 6);
                    ell(g, c(255, 246, 238), vw * 0.7, 34, 12, 12);
                    ell(g, c(236, 214, 226), vw * 0.7 - 4, 30, 3, 2.4);
                    ell(g, c(210, 236, 255), vw * 0.3, 22, 4.5, 4.5);
                    ell(g, c(170, 200, 240), vw * 0.3 + 1.2, 23, 1.4, 1.4);
                    break;
            case 3: for (int k = 0; k < 4; k++) {                                   // sunset cloud streaks
                        ell(g, alpha(c(255, 120, 80), 70), vw * (0.1 + k * 0.28), 78 + k * 5, 56, 3);
                        ell(g, alpha(c(120, 50, 130), 80), vw * (0.2 + k * 0.25), 66 + k * 6, 70, 2.5);
                    }
                    sun(g, vw * 0.36, 112, 15, c(255, 226, 140), c(255, 150, 60), 0, c(255, 200, 100));
                    break;
            case 4: halo(g, vw * 0.8, 26, 7, c(170, 210, 220), 6, 6);
                    ell(g, c(214, 232, 232), vw * 0.8, 26, 7, 7);
                    ell(g, c(170, 196, 200), vw * 0.8 - 2, 24, 1.8, 1.4);
                    ell(g, c(170, 196, 200), vw * 0.8 + 2, 28, 1.4, 1.2);
                    break;
            case 6: LairScenery.paintSky(g, vw); break;
            case 7: CaveScenery.paintSky(g, vw, vh); break;
            default: bloodMoon(g, vw * 0.5, 64, 34);
                    for (int k = 0; k < 6; k++) {                                   // distant smoke columns
                        double sx = vw * (0.08 + 0.17 * k);
                        for (int s = 0; s < 9; s++) ell(g, alpha(c(18, 6, 8), 62), sx + Math.sin(s * 0.9 + k) * 4, 112 - s * 8, 5 + s * 1.2, 6);
                    }
        }
        double horizon = vh * 0.78;
        for (int k = 0; k < 5; k++) ell(g, alpha(HORIZON[th], th == 5 ? 26 : 13), vw * 0.5, horizon - 8 - k * 6 + 22, vw * 0.7, 18 + k * 6);
    }

    private static void sun(Graphics2D g, double cx, double cy, double r, Color core, Color rim, int rays, Color rayColor) {
        for (int k = 0; k < rays; k++) {                                            // soft rays
            double a = k * Math.PI * 2 / rays, w = 0.07;
            poly(g, alpha(rayColor, 10), cx, cy, cx + Math.cos(a - w) * 120, cy + Math.sin(a - w) * 120, cx + Math.cos(a + w) * 120, cy + Math.sin(a + w) * 120);
        }
        halo(g, cx, cy, r, rim, 9, 6);
        ell(g, rim, cx, cy, r, r);
        ell(g, core, cx, cy, r * 0.82, r * 0.82);
    }

    private static void aurora(Graphics2D g, int vw) {
        Color[] cols = { alpha(c(120, 255, 200), 40), alpha(c(190, 140, 255), 34), alpha(c(255, 160, 220), 30) };
        for (int b = 0; b < 3; b++) {
            Path2D.Double p = new Path2D.Double();
            double base = 26 + b * 12;
            p.moveTo(-4, base + 10 * Math.sin(b * 2));
            for (int x = -4; x <= vw + 4; x += 4) p.lineTo(x, base + 10 * Math.sin(x * 0.03 + b * 2) + 6 * Math.sin(x * 0.07 + b));
            for (int x = vw + 4; x >= -4; x -= 4) p.lineTo(x, base + 16 + b * 4 + 9 * Math.sin(x * 0.04 + b * 2) + 5 * Math.sin(x * 0.09));
            p.closePath();
            g.setColor(cols[b]);
            g.fill(p);
        }
    }

    private static void bloodMoon(Graphics2D g, double cx, double cy, double r) {
        for (int k = 9; k >= 1; k--) ell(g, alpha(c(210, 18, 18), 8 + (9 - k)), cx, cy, r + k * 3.4, r + k * 3.4);   // red corona
        ell(g, c(112, 8, 12), cx, cy, r, r);
        ell(g, c(160, 18, 20), cx - 1, cy - 1, r * 0.9, r * 0.9);
        ell(g, c(200, 40, 32), cx - 3, cy - 3, r * 0.62, r * 0.62);
        ell(g, c(226, 76, 52), cx - 6, cy - 6, r * 0.28, r * 0.28);
        ell(g, c(120, 10, 14), cx + 7, cy + 5, 4.2, 3.4);                           // craters
        ell(g, c(120, 10, 14), cx - 5, cy + 9, 3, 2.6);
        ell(g, c(120, 10, 14), cx + 10, cy - 7, 2.4, 2);
        ell(g, alpha(c(16, 2, 4), 170), cx + 2, cy + 1, r * 1.1, 1.6);              // black clouds across the moon
        if (r > 25) {                                                               // the giant final-boss moon: veins and dripping blood
            for (int k = 0; k < 7; k++) {
                double a = k * 0.9 + 0.4, x0 = cx + Math.cos(a) * r * 0.2, y0 = cy + Math.sin(a) * r * 0.2;
                line(g, alpha(c(70, 4, 8), 150), x0, y0, cx + Math.cos(a + 0.25) * r * 0.9, cy + Math.sin(a + 0.25) * r * 0.9, 0.7);
                line(g, alpha(c(70, 4, 8), 120), cx + Math.cos(a + 0.25) * r * 0.55, cy + Math.sin(a + 0.25) * r * 0.55, cx + Math.cos(a + 0.7) * r * 0.8, cy + Math.sin(a + 0.7) * r * 0.8, 0.5);
            }
            for (int k = 0; k < 9; k++) {                                           // blood running down from the moon
                double bx = cx - r * 0.8 + k * r * 0.2, len = 14 + rnd(k, 3, 11) * 34;
                double by0 = cy + Math.sqrt(Math.max(0, r * r - (bx - cx) * (bx - cx))) - 2;
                rect(g, alpha(c(150, 10, 14), 210), bx - 0.5, by0, 1, len);
                ell(g, alpha(c(190, 16, 20), 230), bx, by0 + len + 1, 1.5, 2);
            }
            ell(g, c(18, 2, 6), cx - r * 0.34, cy - r * 0.05, 4.5, 3.2); ell(g, c(18, 2, 6), cx + r * 0.3, cy - r * 0.05, 4.5, 3.2);   // two hollow eyes
            ell(g, c(255, 60, 40), cx - r * 0.34, cy - r * 0.05, 1.8, 1.4); ell(g, c(255, 60, 40), cx + r * 0.3, cy - r * 0.05, 1.8, 1.4);
            poly(g, c(18, 2, 6), cx - 3, cy + r * 0.3, cx + 3, cy + r * 0.3, cx + 1.6, cy + r * 0.5, cx - 1.6, cy + r * 0.5);               // a dark grin
        }
        ell(g, alpha(c(16, 2, 4), 150), cx - 4, cy - 9, r * 0.9, 1.2);
    }

    // ================================================================== hills (two parallax layers)
    private static final Color[][] HILL = {
        { c(150, 196, 138), c(100, 158, 98) },
        { c(150, 170, 110), c(104, 132, 80) },
        { c(180, 150, 228), c(138, 108, 208) },
        { c(66, 36, 80),    c(42, 24, 58) },
        { c(26, 48, 62),    c(18, 38, 50) },
        { c(18, 7, 9),      c(10, 4, 6) },
        { c(40, 14, 30),    c(22, 8, 20) },
        { c(16, 26, 42),    c(8, 14, 26) }
    };

    private static double ridge(int th, int layer, double wx) {
        int base = layer == 0 ? 112 : 128;
        double h;
        if (th == 4 || th == 5 || th == 6 || th == 7) {                                                      // jagged
            h = 14 * Math.abs(Math.sin(wx * 0.045 + layer * 2)) + 9 * Math.abs(Math.sin(wx * 0.12 + layer)) + 3 * Math.sin(wx * 0.31);
            return base - 8 - h * 1.2;
        }
        h = 16 * Math.sin(wx * 0.03 + layer * 2) + 9 * Math.sin(wx * 0.08 + layer) + 4 * Math.sin(wx * 0.21);   // soft rolling
        return base - 10 - h * 1.1;
    }

    public static void paintHills(Graphics2D g, int th, int layer, int stripW, int vh) {
        int n = stripW / 4 + 3;
        double[] xs = new double[n + 2], ys = new double[n + 2];
        Path2D.Double p = new Path2D.Double();
        p.moveTo(0, vh);
        for (int i = 0; i < n; i++) { xs[i] = i * 4; ys[i] = ridge(th, layer, xs[i]); p.lineTo(xs[i], ys[i]); }
        p.lineTo(stripW + 4, vh);
        p.closePath();
        g.setColor(HILL[th][layer]);
        g.fill(p);
        Color rim = th == 3 ? alpha(c(255, 150, 70), 130) : th == 5 ? alpha(c(255, 70, 30), 96) : th == 4 ? alpha(c(120, 170, 190), 46) : th == 6 ? alpha(c(255, 130, 60), 70) : th == 7 ? alpha(c(90, 170, 220), 60) : alpha(c(255, 255, 255), 70);
        g.setColor(rim);
        for (int i = 1; i < n; i++) g.fill(new Rectangle2D.Double(xs[i], ys[i], 4, 1));
        if (th <= 1) ForestScenery.hillExtras(g, th, layer, xs, ys, n, HILL[th][layer]);
        if (layer == 0 && th == 2) floatingIslands(g, stripW);
        if (layer == 1 && th == 5) {                                                  // glowing lava veins on the black rock
            for (int i = 3; i < n - 3; i += 6) {
                double x = xs[i], y = ys[i] + 4;
                for (int seg = 0; seg < 3; seg++) {
                    double nx = x + (rnd(i, seg, 4) - 0.5) * 7, ny = y + 3 + rnd(i, seg, 5) * 3;
                    line(g, alpha(c(255, 70, 20), 130), x, y, nx, ny, 0.9);
                    line(g, alpha(c(255, 170, 60), 170), x, y, nx, ny, 0.45);
                    x = nx; y = ny;
                }
            }
        }
    }

    private static void windmill(Graphics2D g, double x) {
        double y = ridge(0, 0, x) + 3;
        poly(g, c(250, 240, 226), x - 4, y, x + 4, y, x + 2.6, y - 16, x - 2.6, y - 16);
        poly(g, c(220, 200, 190), x + 1, y, x + 4, y, x + 2.6, y - 16, x + 1, y - 16);
        poly(g, c(214, 76, 70), x - 4, y - 16, x + 4, y - 16, x, y - 23);
        rect(g, c(120, 80, 60), x - 1, y - 6, 2, 6);
        for (int k = 0; k < 4; k++) {
            double a = Math.PI / 4 + k * Math.PI / 2;
            line(g, c(250, 250, 246), x, y - 14, x + Math.cos(a) * 13, y - 14 + Math.sin(a) * 13, 1.0);
            double sx = x + Math.cos(a) * 8, sy = y - 14 + Math.sin(a) * 8;
            AffineTransform old = g.getTransform();
            g.rotate(a, sx, sy);
            rect(g, c(255, 255, 255), sx - 4, sy - 1.6, 8, 3.2);
            g.setTransform(old);
        }
        ell(g, c(160, 100, 90), x, y - 14, 1.3, 1.3);
    }

    private static void floatingIslands(Graphics2D g, int stripW) {
        for (int k = 0; k < 4; k++) {
            double ix = stripW * (0.12 + 0.24 * k) + rnd(k, 1, 1) * 20, iy = 44 + (k % 2) * 22, iw = 26 + 6 * (k % 3);
            poly(g, c(118, 92, 150), ix - iw / 2, iy, ix + iw / 2, iy, ix + iw * 0.15, iy + iw * 0.7, ix, iy + iw * 0.95, ix - iw * 0.2, iy + iw * 0.6);
            poly(g, c(86, 64, 120), ix + iw * 0.1, iy, ix + iw / 2, iy, ix + iw * 0.15, iy + iw * 0.7, ix, iy + iw * 0.95);
            line(g, alpha(c(255, 255, 255), 90), ix + iw * 0.2, iy + 3, ix + iw * 0.2, iy + iw * 0.7 + 38, 1.6);        // little waterfall
            ell(g, alpha(c(255, 255, 255), 50), ix + iw * 0.2, iy + iw * 0.7 + 38, 5, 2);
            ell(g, c(150, 226, 170), ix, iy, iw / 2, 3.4);
            ell(g, c(196, 250, 196), ix - iw * 0.15, iy - 1, iw * 0.25, 1.4);
            rect(g, c(190, 160, 150), ix - 0.7, iy - 9, 1.4, 9);
            ell(g, c(255, 170, 214), ix, iy - 11, 4.6, 3.8);
            ell(g, c(255, 214, 232), ix - 1.2, iy - 12.4, 2.2, 1.6);
            poly(g, c(150, 236, 255), ix + iw * 0.3, iy, ix + iw * 0.33, iy - 6, ix + iw * 0.37, iy);
        }
    }

    // ================================================================== props (trees, crystals, graves, burning things)
    /** Paints one wide strip of scenery props. Returns the places where fires burn (used by the animated flames). */
    public static List<double[]> paintProps(Graphics2D g, int th, int stripW) {
        List<double[]> fires = new ArrayList<>();
        int span = th == 2 ? 46 : th <= 1 ? 84 : 52;
        int count = stripW / span + 3;
        double ground = 152;
        for (int idx = 0; idx < count; idx++) {
            double bx = idx * span + rnd(idx, 1, 1) * 16 + 10;
            switch (th) {
                case 0: case 1: ForestScenery.paintProp(g, th, bx, ground, idx); break;
                case 2: if (idx % 3 == 2) willow(g, bx, ground, idx); else crystalCluster(g, bx, ground, idx); break;
                case 3: duskTree(g, bx, ground, idx); break;
                case 4: graveyard(g, bx, ground, idx); break;
                case 6: LairScenery.paintProp(g, bx, ground, idx, fires); break;
                case 7: CaveScenery.paintProp(g, bx, ground, idx, fires); break;
                default: burnt(g, bx, ground, idx, fires);
            }
        }
        return fires;
    }

    private static void blossomTree(Graphics2D g, double bx, double ground, int idx) {
        double h = 56 + rnd(idx, 2, 2) * 30, w = 5 + rnd(idx, 3, 3) * 3;
        poly(g, c(238, 232, 222), bx - w, ground, bx - w * 0.5, ground - h, bx + w * 0.5, ground - h, bx + w, ground);
        poly(g, c(206, 196, 190), bx + w * 0.2, ground, bx + w * 0.5, ground - h, bx + w, ground);
        for (int k = 0; k < 5; k++) rect(g, c(96, 84, 80), bx - w * 0.5 + rnd(idx, k, 8) * w * 0.8, ground - 8 - k * h / 5.5, 1.6, 0.9);
        line(g, c(226, 218, 208), bx, ground - h * 0.55, bx - 15, ground - h * 0.8, 2.2);
        line(g, c(226, 218, 208), bx, ground - h * 0.45, bx + 16, ground - h * 0.74, 2.2);
        double top = ground - h;
        for (int k = 0; k < 9; k++) {
            double ox = (rnd(idx, k, 4) - 0.5) * 40, oy = (rnd(idx, k, 5) - 0.5) * 20, r = 11 + rnd(idx, k, 6) * 9;
            ell(g, c(236, 126, 170), bx + ox + 1.5, top + oy + 2, r, r * 0.8);
        }
        for (int k = 0; k < 9; k++) {
            double ox = (rnd(idx, k, 4) - 0.5) * 40, oy = (rnd(idx, k, 5) - 0.5) * 20, r = 11 + rnd(idx, k, 6) * 9;
            ell(g, c(255, 174, 206), bx + ox, top + oy, r, r * 0.8);
            ell(g, c(255, 214, 232), bx + ox - r * 0.3, top + oy - r * 0.3, r * 0.5, r * 0.36);
        }
        for (int k = 0; k < 10; k++) ell(g, c(255, 255, 255), bx + (rnd(idx, k, 7) - 0.5) * 50, top + (rnd(idx, k, 9) - 0.5) * 30, 0.8, 0.8);
    }

    private static void flowerCluster(Graphics2D g, double bx, double ground, int idx) {
        for (int k = 0; k < 4; k++) {
            double fx = bx + (k - 1.5) * 9 + rnd(idx, k, 1) * 4, fh = 24 + rnd(idx, k, 2) * 26;
            line(g, c(60, 160, 80), fx, ground, fx + (rnd(idx, k, 3) - 0.5) * 4, ground - fh, 1.5);
            ell(g, c(70, 176, 90), fx - 4, ground - fh * 0.4, 4, 1.6);
            ell(g, c(70, 176, 90), fx + 4, ground - fh * 0.6, 4, 1.6);
            double hx = fx, hy = ground - fh;
            if (k % 2 == 0) {                                                               // giant daisy
                Color petal = k == 0 ? c(255, 255, 255) : c(255, 196, 226);
                for (int p = 0; p < 9; p++) { double a = p * Math.PI * 2 / 9; ell(g, petal, hx + Math.cos(a) * 4.6, hy + Math.sin(a) * 4.6, 2.6, 1.7); }
                halo(g, hx, hy, 2.6, c(255, 220, 90), 20, 4);
                ell(g, c(255, 210, 80), hx, hy, 2.6, 2.6);
            } else {                                                                        // glowing lantern flower
                halo(g, hx, hy, 4, c(255, 236, 140), 16, 5);
                ell(g, c(255, 236, 140), hx, hy, 4, 5);
                ell(g, c(255, 252, 214), hx - 1, hy - 1.4, 1.8, 2.2);
            }
        }
    }

    private static void forestTree(Graphics2D g, double bx, double ground, int idx) {
        double h = 58 + rnd(idx, 2, 2) * 34, w = 6 + rnd(idx, 3, 3) * 4;
        poly(g, c(98, 68, 46), bx - w * 1.5, ground, bx - w * 0.5, ground - h, bx + w * 0.5, ground - h, bx + w * 1.5, ground);
        poly(g, c(72, 48, 34), bx + w * 0.1, ground, bx + w * 0.5, ground - h, bx + w * 1.5, ground);
        line(g, c(98, 68, 46), bx, ground - h * 0.6, bx - 16, ground - h * 0.85, 2.4);
        line(g, c(98, 68, 46), bx, ground - h * 0.5, bx + 17, ground - h * 0.78, 2.4);
        double top = ground - h;
        for (int k = 0; k < 9; k++) { double ox = (rnd(idx, k, 4) - 0.5) * 44, oy = (rnd(idx, k, 5) - 0.5) * 22, r = 12 + rnd(idx, k, 6) * 9; ell(g, c(30, 104, 70), bx + ox + 1.5, top + oy + 2.5, r, r * 0.8); }
        for (int k = 0; k < 9; k++) {
            double ox = (rnd(idx, k, 4) - 0.5) * 44, oy = (rnd(idx, k, 5) - 0.5) * 22, r = 12 + rnd(idx, k, 6) * 9;
            ell(g, c(54, 152, 98), bx + ox, top + oy, r, r * 0.8);
            ell(g, c(112, 204, 134), bx + ox - r * 0.3, top + oy - r * 0.35, r * 0.5, r * 0.34);
        }
        for (int k = 0; k < 7; k++) {                                                       // hanging vines with blossoms
            double vx = bx - 22 + k * 7.5 + rnd(idx, k, 11) * 3, vl = 14 + rnd(idx, k, 12) * 26;
            line(g, c(40, 120, 80), vx, top + 8, vx + 1, top + 8 + vl, 0.8);
            for (double s = 6; s < vl; s += 6) ell(g, k % 2 == 0 ? c(255, 170, 210) : c(255, 236, 140), vx + 0.5, top + 8 + s, 1.1, 1.1);
        }
        for (int k = 0; k < 8; k++) { double fx = bx + (rnd(idx, k, 13) - 0.5) * 50, fy = top + (rnd(idx, k, 14) - 0.5) * 24; halo(g, fx, fy, 0.9, c(255, 240, 160), 22, 3); ell(g, c(255, 250, 200), fx, fy, 0.8, 0.8); }
        for (int k = 0; k < 3; k++) {                                                       // giant glowing mushrooms at the roots
            double mx = bx + (k - 1) * 16 + rnd(idx, k, 15) * 6, mh = 7 + rnd(idx, k, 16) * 8;
            Color cap = new Color[] { c(90, 230, 220), c(190, 120, 255), c(255, 130, 120) }[(idx + k) % 3];
            halo(g, mx, ground - mh, mh * 0.8, cap, 12, 4);
            rect(g, c(246, 236, 214), mx - 1.4, ground - mh, 2.8, mh);
            ell(g, mix(cap, Color.BLACK, 0.25), mx, ground - mh, mh * 0.95, mh * 0.55);
            ell(g, cap, mx, ground - mh - 0.6, mh * 0.88, mh * 0.5);
            ell(g, c(255, 255, 255), mx - mh * 0.3, ground - mh - 1.2, 1.1, 0.8);
            ell(g, c(255, 255, 255), mx + mh * 0.35, ground - mh - 0.2, 0.9, 0.7);
        }
    }

    private static void crystalCluster(Graphics2D g, double bx, double ground, int idx) {
        Color[][] sets = {
            { c(120, 230, 255), c(200, 250, 255), c(50, 140, 210) },
            { c(190, 140, 255), c(235, 210, 255), c(110, 70, 190) },
            { c(255, 160, 220), c(255, 220, 240), c(200, 90, 160) }
        };
        int n = 3 + hash(idx, 1, 5) % 3;
        for (int k = 0; k < n; k++) {
            Color[] s = sets[(idx + k) % 3];
            double cx = bx + (k - n / 2.0) * 9 + rnd(idx, k, 2) * 4, h = 22 + rnd(idx, k, 3) * 42, w = 7 + rnd(idx, k, 4) * 6;
            halo(g, cx, ground - h * 0.45, w * 0.8, s[0], 8, 5);
            poly(g, s[0], cx - w / 2, ground, cx - w / 2, ground - h * 0.72, cx, ground - h, cx + w / 2, ground - h * 0.72, cx + w / 2, ground);
            poly(g, s[1], cx - w / 2, ground, cx - w / 2, ground - h * 0.72, cx, ground - h, cx - w * 0.05, ground - h * 0.35);
            poly(g, s[2], cx + w * 0.05, ground, cx + w / 2, ground - h * 0.72, cx + w / 2, ground, cx + w * 0.05, ground);
            line(g, alpha(c(255, 255, 255), 190), cx - w * 0.3, ground - h * 0.2, cx - w * 0.3, ground - h * 0.62, 0.8);
            ell(g, c(255, 255, 255), cx, ground - h + 1, 0.9, 0.9);
        }
        for (int k = 0; k < 5; k++) ell(g, alpha(c(255, 255, 255), 220), bx + (rnd(idx, k, 7) - 0.5) * 44, ground - 8 - rnd(idx, k, 8) * 50, 0.8, 0.8);   // sparkles
    }

    private static void willow(Graphics2D g, double bx, double ground, int idx) {
        double h = 50 + rnd(idx, 2, 2) * 20;
        poly(g, c(120, 86, 130), bx - 5, ground, bx - 2.5, ground - h, bx + 2.5, ground - h, bx + 5, ground);
        double top = ground - h;
        for (int k = 0; k < 6; k++) { double ox = (k - 2.5) * 8, r = 14 - Math.abs(k - 2.5) * 1.5; ell(g, c(150, 100, 212), bx + ox, top + Math.abs(k - 2.5) * 1.2, r, r * 0.7); ell(g, c(190, 150, 240), bx + ox - 2, top - 3 + Math.abs(k - 2.5) * 1.2, r * 0.5, r * 0.3); }
        for (int k = 0; k < 14; k++) {
            double sx = bx - 24 + k * 3.6, sl = 16 + rnd(idx, k, 3) * 26;
            line(g, alpha(c(214, 176, 255), 190), sx, top + 4, sx + Math.sin(k) * 1.5, top + 4 + sl, 0.7);
            for (double s = 5; s < sl; s += 7) { halo(g, sx, top + 4 + s, 0.7, c(140, 240, 255), 22, 2); ell(g, c(170, 250, 255), sx, top + 4 + s, 0.8, 0.8); }
        }
    }

    private static void duskTree(Graphics2D g, double bx, double ground, int idx) {
        Color dark = c(24, 14, 38), rim = alpha(c(255, 140, 70), 90);
        if (idx % 5 == 3) { bahayKubo(g, bx, ground); return; }
        if (idx % 5 == 1) {                                                                 // bamboo clump
            for (int k = 0; k < 6; k++) {
                double x = bx - 10 + k * 4, h = 50 + rnd(idx, k, 2) * 36;
                line(g, dark, x, ground, x + (k - 3) * 0.6, ground - h, 1.4);
                for (int l = 0; l < 4; l++) { line(g, dark, x + (k - 3) * 0.5, ground - h + l * 9, x - 7, ground - h + l * 9 - 4, 0.9); line(g, dark, x + (k - 3) * 0.5, ground - h + l * 9, x + 7, ground - h + l * 9 - 4, 0.9); }
            }
            return;
        }
        double h = 56 + rnd(idx, 2, 2) * 34, w = 6 + rnd(idx, 3, 3) * 4;
        poly(g, dark, bx - w, ground, bx - w * 0.5, ground - h, bx + w * 0.5, ground - h, bx + w, ground);
        double top = ground - h;
        for (int k = 0; k < 8; k++) { double ox = (rnd(idx, k, 4) - 0.5) * 42, oy = (rnd(idx, k, 5) - 0.5) * 22, r = 12 + rnd(idx, k, 6) * 9; ell(g, dark, bx + ox, top + oy, r, r * 0.8); }
        for (int k = 0; k < 8; k++) { double ox = (rnd(idx, k, 4) - 0.5) * 42, oy = (rnd(idx, k, 5) - 0.5) * 22, r = 12 + rnd(idx, k, 6) * 9; ell(g, rim, bx + ox - r * 0.55, top + oy - r * 0.3, r * 0.3, r * 0.5); }   // sunset rim light
    }

    private static void bahayKubo(Graphics2D g, double bx, double ground) {
        Color dark = c(26, 16, 36), roof = c(18, 10, 28);
        for (double x : new double[] { -14, -5, 6, 15 }) rect(g, dark, bx + x, ground - 22, 2, 22);
        rect(g, dark, bx - 18, ground - 24, 38, 3);
        rect(g, dark, bx - 15, ground - 40, 32, 16);
        poly(g, roof, bx - 22, ground - 38, bx + 24, ground - 38, bx + 1, ground - 62);
        for (double x : new double[] { -9, 5 }) { halo(g, bx + x + 2.5, ground - 34, 3, c(255, 196, 96), 14, 4); rect(g, c(255, 200, 100), bx + x, ground - 37, 5, 6); rect(g, c(120, 60, 30), bx + x + 2.2, ground - 37, 0.6, 6); }
        for (int s = 0; s < 4; s++) rect(g, dark, bx + 17 + s * 0.8, ground - 24 + s * 6, 4, 1.2);
    }

    private static void graveyard(Graphics2D g, double bx, double ground, int idx) {
        Color dark = c(32, 44, 66), hi = c(92, 120, 146);
        switch (idx % 9) {
            case 7: {                                                                          // a gallows with something hanging from it
                rect(g, dark, bx - 12, ground - 54, 3, 55); rect(g, dark, bx - 12, ground - 54, 28, 3);
                poly(g, dark, bx - 9, ground - 51, bx - 3, ground - 51, bx - 9, ground - 43);
                line(g, c(60, 54, 40), bx + 10, ground - 51, bx + 10, ground - 38, 0.8);
                ell(g, dark, bx + 10, ground - 35, 2.6, 2.8);
                poly(g, dark, bx + 7.5, ground - 33, bx + 12.5, ground - 33, bx + 13.5, ground - 18, bx + 6.5, ground - 18);
                line(g, dark, bx + 8.5, ground - 18, bx + 8, ground - 12, 1.1); line(g, dark, bx + 11.5, ground - 18, bx + 12, ground - 12, 1.1);
                rect(g, hi, bx - 12, ground - 54, 1, 55);
                break;
            }
            case 8: {                                                                          // a weeping angel statue
                rect(g, dark, bx - 7, ground - 10, 14, 11); rect(g, hi, bx - 7, ground - 10, 14, 1);
                poly(g, dark, bx - 4, ground - 10, bx - 3, ground - 30, bx + 3, ground - 30, bx + 4, ground - 10);
                ell(g, dark, bx, ground - 33, 3.4, 3.8);
                poly(g, dark, bx - 3, ground - 28, bx - 17, ground - 46, bx - 15, ground - 24);
                poly(g, dark, bx + 3, ground - 28, bx + 17, ground - 46, bx + 15, ground - 24);
                poly(g, dark, bx - 3, ground - 30, bx + 1, ground - 24, bx - 4, ground - 22);        // hands over the face
                rect(g, alpha(hi, 140), bx - 3, ground - 30, 1, 18);
                break;
            }
            case 0:  ell(g, dark, bx, ground - 22, 7, 7); rect(g, dark, bx - 7, ground - 22, 14, 23);
                     rect(g, hi, bx - 3, ground - 24, 6, 1); rect(g, hi, bx - 3, ground - 20, 6, 1); rect(g, alpha(hi, 120), bx - 6, ground - 20, 1, 20); break;
            case 1:  rect(g, dark, bx - 2, ground - 40, 4, 41); rect(g, dark, bx - 9, ground - 32, 18, 4); rect(g, hi, bx - 2, ground - 40, 1, 41); break;
            case 2:  line(g, dark, bx, ground, bx, ground - 58, 3);
                     line(g, dark, bx, ground - 40, bx - 16, ground - 56, 1.6); line(g, dark, bx, ground - 32, bx + 15, ground - 50, 1.6);
                     line(g, dark, bx - 16, ground - 56, bx - 20, ground - 66, 1.2); line(g, dark, bx + 15, ground - 50, bx + 22, ground - 58, 1.2); break;
            case 3:  rect(g, dark, bx - 5, ground - 26, 10, 27); ell(g, dark, bx, ground - 32, 4, 4);
                     poly(g, dark, bx - 5, ground - 24, bx - 16, ground - 34, bx - 5, ground - 14); poly(g, dark, bx + 5, ground - 24, bx + 12, ground - 30, bx + 5, ground - 14); break;
            case 4:  for (int k = 0; k < 7; k++) { rect(g, dark, bx - 20 + k * 6, ground - 20, 1.4, 21); poly(g, dark, bx - 20 + k * 6 - 1, ground - 20, bx - 20 + k * 6 + 0.7, ground - 25, bx - 20 + k * 6 + 2.4, ground - 20); }
                     rect(g, dark, bx - 21, ground - 14, 38, 1.2); break;
            case 5:  rect(g, dark, bx - 14, ground - 26, 28, 27); poly(g, dark, bx - 17, ground - 26, bx + 17, ground - 26, bx, ground - 40);
                     ell(g, c(4, 6, 12), bx, ground - 10, 5, 9); rect(g, c(4, 6, 12), bx - 5, ground - 10, 10, 11); rect(g, hi, bx - 14, ground - 26, 28, 1); break;
            default: rect(g, dark, bx - 1, ground - 40, 2, 41); rect(g, dark, bx - 4, ground - 42, 8, 2);          // lamp post with a ghostly green flame
                     halo(g, bx, ground - 47, 4, c(120, 255, 170), 14, 6);
                     poly(g, c(120, 255, 170), bx - 2.2, ground - 43, bx + 2.2, ground - 43, bx, ground - 52);
                     poly(g, c(220, 255, 230), bx - 0.9, ground - 43, bx + 0.9, ground - 43, bx, ground - 48);
        }
    }

    private static void burnt(Graphics2D g, double bx, double ground, int idx, List<double[]> fires) {
        Color dark = c(14, 8, 9), hi = c(52, 22, 20);
        switch (idx % 6) {
            case 4: {                                                                          // dead tree with watching red eyes
                double h = 60 + rnd(idx, 4, 4) * 26;
                poly(g, dark, bx - 6, ground, bx - 3, ground - h, bx + 3, ground - h, bx + 7, ground);
                line(g, dark, bx, ground - h * 0.7, bx - 20, ground - h * 1.0, 2); line(g, dark, bx, ground - h * 0.6, bx + 21, ground - h * 0.95, 2);
                for (int k = 0; k < 2; k++) {
                    double ex = bx - 3 + k * 6, ey = ground - h * 0.45;
                    ell(g, c(4, 0, 0), ex, ey, 2, 1.4);
                    halo(g, ex, ey, 1.8, c(255, 30, 20), 14, 4);
                    ell(g, c(255, 70, 40), ex, ey, 1.0, 0.8);
                }
                poly(g, c(4, 0, 0), bx - 4, ground - h * 0.3, bx + 4, ground - h * 0.3, bx + 2.4, ground - h * 0.22, bx - 2.4, ground - h * 0.22);   // gaping mouth
                break;
            }
            case 5: {                                                                          // skulls impaled on stakes
                for (int k = 0; k < 4; k++) {
                    double sx = bx - 15 + k * 10, sh = 22 + (k % 2) * 12;
                    rect(g, dark, sx - 0.7, ground - sh, 1.4, sh);
                    ell(g, c(206, 196, 170), sx, ground - sh - 2, 2.6, 2.4);
                    rect(g, c(206, 196, 170), sx - 1.4, ground - sh - 1, 2.8, 1.6);
                    rect(g, c(26, 4, 6), sx - 1.5, ground - sh - 3, 1.1, 1.2); rect(g, c(26, 4, 6), sx + 0.4, ground - sh - 3, 1.1, 1.2);
                    rect(g, alpha(c(170, 10, 14), 220), sx - 0.3, ground - sh + 0.6, 0.6, 5 + k);                    // blood drips down the stake
                }
                break;
            }
            case 0: {                                                                          // charred tree on fire
                double h = 54 + rnd(idx, 2, 2) * 30;
                poly(g, dark, bx - 6, ground, bx - 2.5, ground - h, bx + 2.5, ground - h, bx + 6, ground);
                poly(g, hi, bx - 6, ground, bx - 2.5, ground - h, bx - 1, ground - h, bx - 3, ground);
                line(g, dark, bx, ground - h * 0.6, bx - 17, ground - h * 0.9, 2.2); line(g, dark, bx, ground - h * 0.5, bx + 18, ground - h * 0.8, 2.2);
                line(g, dark, bx - 17, ground - h * 0.9, bx - 22, ground - h * 1.0, 1.3);
                fires.add(new double[] { bx, ground - h, 11 }); fires.add(new double[] { bx - 17, ground - h * 0.9, 7 }); fires.add(new double[] { bx + 18, ground - h * 0.8, 8 });
                break;
            }
            case 1: {                                                                          // burning bahay kubo frame
                for (double x : new double[] { -14, -5, 6, 15 }) rect(g, dark, bx + x, ground - 22, 2, 22);
                rect(g, dark, bx - 18, ground - 24, 38, 3);
                for (double x : new double[] { -14, 6, 15 }) rect(g, dark, bx + x, ground - 40, 1.6, 16);
                poly(g, dark, bx - 22, ground - 38, bx - 20, ground - 40, bx + 1, ground - 62, bx + 2, ground - 60, bx - 19, ground - 37);
                poly(g, dark, bx + 22, ground - 38, bx + 20, ground - 40, bx + 1, ground - 62, bx + 0, ground - 60, bx + 19, ground - 37);
                fires.add(new double[] { bx, ground - 58, 16 }); fires.add(new double[] { bx - 8, ground - 32, 9 }); fires.add(new double[] { bx + 10, ground - 30, 8 });
                break;
            }
            case 2: {                                                                          // stump with embers
                rect(g, dark, bx - 6, ground - 12, 12, 13); poly(g, dark, bx - 6, ground - 12, bx - 3, ground - 17, bx + 1, ground - 13, bx + 6, ground - 18, bx + 6, ground - 12);
                fires.add(new double[] { bx, ground - 14, 6 });
                break;
            }
            default: {                                                                         // volcanic spire with lava veins
                double h = 40 + rnd(idx, 1, 7) * 50, w = 9 + rnd(idx, 2, 7) * 9;
                poly(g, dark, bx - w, ground, bx - w * 0.2, ground - h, bx + w * 0.3, ground - h * 0.7, bx + w, ground);
                poly(g, hi, bx - w, ground, bx - w * 0.2, ground - h, bx - w * 0.2, ground - h * 0.5, bx - w * 0.6, ground);
                for (int k = 0; k < 3; k++) { line(g, alpha(c(255, 80, 24), 200), bx - w * 0.2 + k * 3, ground - h * 0.8 + k * 8, bx - w * 0.1 + k * 2, ground - h * 0.4 + k * 9, 0.9); line(g, alpha(c(255, 190, 70), 220), bx - w * 0.15 + k * 3, ground - h * 0.6, bx - w * 0.1 + k * 2, ground - h * 0.4 + k * 9, 0.5); }
                fires.add(new double[] { bx + 2, ground, 7 });
            }
        }
    }

    // ================================================================== ground tiles
    private static final Color[] DIRT_TOP = { c(106, 78, 54), c(100, 72, 52), c(112, 84, 104), c(82, 54, 46), c(62, 66, 74), c(50, 34, 36), c(88, 62, 72), c(60, 70, 90) };
    private static final Color[] DIRT_BOT = { c(58, 42, 34), c(56, 42, 34), c(66, 50, 80), c(42, 30, 32), c(34, 38, 48), c(22, 14, 16), c(44, 22, 26), c(30, 36, 52) };
    private static final Color[] GRASS = { c(66, 176, 80), c(52, 160, 94), c(176, 128, 230), c(92, 100, 46), c(72, 92, 84), c(58, 24, 24), c(120, 60, 40), c(60, 130, 120) };
    private static final Color[] GRASS_TOP = { c(130, 226, 100), c(120, 224, 130), c(228, 186, 255), c(150, 150, 60), c(112, 142, 126), c(255, 120, 40), c(224, 140, 70), c(120, 150, 186) };

    private static boolean isSolid(boolean[][] solid, int cols, int rows, int c, int r) {
        if (c < 0 || c >= cols) return true;
        if (r < 0 || r >= rows) return false;
        return solid[r][c];
    }

    public static void paintTiles(Graphics2D g, int th, boolean[][] solid, int cols, int rows) {
        final int T = Level.TILE;
        Color grass = GRASS[th], grassTop = GRASS_TOP[th], grassDark = mix(grass, Color.BLACK, 0.35);
        for (int r = 0; r < rows; r++) {
            for (int cc = 0; cc < cols; cc++) {
                if (!solid[r][cc]) continue;
                double x = cc * T, y = r * T;
                if (th == 7) {
                    CaveScenery.paintTile(g, cc, r, x, y, !isSolid(solid, cols, rows, cc, r - 1), !isSolid(solid, cols, rows, cc, r + 1),
                            !isSolid(solid, cols, rows, cc - 1, r), !isSolid(solid, cols, rows, cc + 1, r));
                    continue;
                }
                if (th == 6) {
                    LairScenery.paintTile(g, cc, r, x, y, !isSolid(solid, cols, rows, cc, r - 1), !isSolid(solid, cols, rows, cc, r + 1),
                            !isSolid(solid, cols, rows, cc - 1, r), !isSolid(solid, cols, rows, cc + 1, r), r >= rows - 1);
                    continue;
                }
                boolean top = !isSolid(solid, cols, rows, cc, r - 1), left = !isSolid(solid, cols, rows, cc - 1, r);
                boolean right = !isSolid(solid, cols, rows, cc + 1, r), bottom = !isSolid(solid, cols, rows, cc, r + 1);
                double depth = Math.min(1.0, r / (double) rows + 0.1);
                Color base = mix(DIRT_TOP[th], DIRT_BOT[th], depth);
                for (int band = 0; band < 4; band++) { g.setColor(mix(base, Color.BLACK, band * 0.07)); g.fill(new Rectangle2D.Double(x, y + band * 4, T, 4)); }
                for (int k = 0; k < 9; k++) {
                    double px = x + rnd(cc, r, k) * 14, py = y + 3 + rnd(cc, r, k + 20) * 12, pr = 0.5 + rnd(cc, r, k + 40) * 1.5;
                    g.setColor(k % 3 == 0 ? mix(base, Color.WHITE, 0.22) : mix(base, Color.BLACK, 0.3));
                    g.fill(new Ellipse2D.Double(px, py, pr * 1.4, pr));
                }
                if (th <= 1) ForestScenery.tileDetail(g, th, cc, r, x, y, base);
                if (th == 5) {                                                                // glowing lava cracks in the black rock
                    if (rnd(cc, r, 60) < 0.42) {
                        double px = x + 2 + rnd(cc, r, 62) * 11, py = y + 3;
                        for (int seg = 0; seg < 3; seg++) {                                     // a jagged crack, 3 bends
                            double nx = px + (rnd(cc, r, 64 + seg) - 0.5) * 6, ny = py + 2.6 + rnd(cc, r, 68 + seg) * 2.4;
                            line(g, alpha(c(255, 100, 30), 80), px, py, nx, ny, 2.2);
                            line(g, c(255, 140 + seg * 20, 50), px, py, nx, ny, 0.8);
                            px = nx; py = ny;
                        }
                    }
                } else if (rnd(cc, r, 77) < 0.25) {
                    g.setColor(mix(base, Color.BLACK, 0.5));
                    double cx0 = x + 3 + rnd(cc, r, 78) * 8, cy0 = y + 4;
                    g.draw(new Line2D.Double(cx0, cy0, cx0 + 2, cy0 + 3)); g.draw(new Line2D.Double(cx0 + 2, cy0 + 3, cx0 + 1, cy0 + 7));
                }
                if (left)  { g.setColor(new Color(0, 0, 0, 80)); g.fill(new Rectangle2D.Double(x, y, 1.2, T)); }
                if (right) { g.setColor(new Color(0, 0, 0, 80)); g.fill(new Rectangle2D.Double(x + T - 1.2, y, 1.2, T)); }
                if (bottom) {
                    g.setColor(new Color(0, 0, 0, 100)); g.fill(new Rectangle2D.Double(x, y + T - 2.5, T, 2.5));
                    g.setColor(grassDark);
                    for (int k = 0; k < 4; k++) g.fill(new Rectangle2D.Double(x + 1 + k * 4 + rnd(cc, r, k + 90) * 2, y + T, 0.7, 1.5 + rnd(cc, r, k + 95) * 3));
                }
                if (top) topDecor(g, th, cc, r, x, y, grass, grassTop);
            }
        }
    }

    private static void topDecor(Graphics2D g, int th, int cc, int r, double x, double y, Color grass, Color grassTop) {
        final int T = Level.TILE;
        if (th <= 1) { ForestScenery.topDecor(g, th, cc, r, x, y); return; }
        g.setColor(grass); g.fill(new Rectangle2D.Double(x, y, T, 3.2));
        g.setColor(grassTop); g.fill(new Rectangle2D.Double(x, y, T, 0.9));
        for (int k = 0; k < 11; k++) {
            double bx = x + k * 1.5 + rnd(cc, r, k + 120) * 0.9, hgt = 1.6 + rnd(cc, r, k + 140) * 2.2;
            g.setColor(k % 2 == 0 ? grassTop : grass);
            g.fill(new Rectangle2D.Double(bx, y - hgt, 0.7, hgt + 0.5));
        }
        double roll = rnd(cc, r, 150), fx = x + 2 + rnd(cc, r, 151) * 11;
        if (th == 0 && roll < 0.42) {                                                          // meadow flowers in many colours
            Color fc = new Color[] { c(255, 255, 255), c(255, 186, 220), c(255, 228, 110), c(150, 200, 255) }[hash(cc, r, 152) % 4];
            g.setColor(grass); g.fill(new Rectangle2D.Double(fx + 0.4, y - 2.4, 0.4, 2.4));
            ell(g, fc, fx + 0.6, y - 3.2, 1.3, 1.3); ell(g, c(255, 214, 90), fx + 0.6, y - 3.2, 0.5, 0.5);
        } else if (th == 1 && roll < 0.3) {                                                    // glowing mushrooms
            Color cap = new Color[] { c(90, 230, 220), c(190, 120, 255), c(255, 140, 130) }[hash(cc, r, 152) % 3];
            halo(g, fx, y - 2, 1.6, cap, 20, 3);
            rect(g, c(246, 236, 214), fx - 0.4, y - 2.2, 0.8, 2.2);
            ell(g, cap, fx, y - 2.6, 2, 1.3);
            ell(g, c(255, 255, 255), fx - 0.6, y - 2.9, 0.4, 0.3);
        } else if (th == 2 && roll < 0.4) {                                                    // crystal shards and sparkles
            Color cc2 = new Color[] { c(150, 230, 255), c(210, 160, 255), c(255, 180, 226) }[hash(cc, r, 152) % 3];
            poly(g, cc2, fx - 0.9, y, fx - 0.4, y - 4.2, fx + 0.5, y);
            poly(g, mix(cc2, Color.WHITE, 0.5), fx - 0.9, y, fx - 0.4, y - 4.2, fx - 0.4, y);
            poly(g, mix(cc2, Color.BLACK, 0.25), fx + 0.3, y, fx + 1.6, y - 2.6, fx + 2.4, y);
            ell(g, c(255, 255, 255), fx + 4, y - 3, 0.5, 0.5);
        } else if (th == 3 && roll < 0.35) {                                                   // tall dusk grass, backlit
            for (int k = 0; k < 4; k++) line(g, c(56, 52, 30), fx + k * 0.9, y, fx + k * 0.9 + (k - 1.5) * 0.6, y - 4 - k % 2 * 1.5, 0.5);
        } else if (th == 4 && roll < 0.14) {                                                   // a little skull
            ell(g, c(214, 218, 206), fx, y - 1.6, 1.7, 1.5); rect(g, c(214, 218, 206), fx - 0.9, y - 1, 1.8, 1);
            rect(g, c(20, 24, 30), fx - 1, y - 2.2, 0.8, 0.8); rect(g, c(20, 24, 30), fx + 0.2, y - 2.2, 0.8, 0.8);
        } else if (th == 5 && roll < 0.2) {                                                    // pool of blood
            ell(g, c(90, 4, 8), fx, y + 0.2, 4.6, 1.2);
            ell(g, c(160, 10, 16), fx - 0.5, y, 3.2, 0.7);
            rect(g, alpha(c(255, 120, 110), 120), fx - 1.5, y - 0.3, 1.5, 0.3);
        } else if (th == 5 && roll < 0.3) {                                                    // a skull in the dirt
            ell(g, c(206, 196, 170), fx, y - 1.6, 1.8, 1.6); rect(g, c(206, 196, 170), fx - 1, y - 1, 2, 1);
            rect(g, c(26, 4, 6), fx - 1.1, y - 2.2, 0.8, 0.8); rect(g, c(26, 4, 6), fx + 0.3, y - 2.2, 0.8, 0.8);
        } else if (th == 5 && roll < 0.55) {                                                   // burning embers on the scorched ground
            rect(g, c(255, 150, 50), fx, y - 0.6, 1.6, 0.9);
            rect(g, c(255, 210, 100), fx + 0.4, y - 0.9, 0.7, 0.5);
        }
    }
}

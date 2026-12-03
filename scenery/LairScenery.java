package sugilanon.scenery;

import sugilanon.world.*;
import sugilanon.enemy.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * Scenery of theme 6, the Tikbalang's Lair (level 4 boss arena): carved stone bricks, packed red earth,
 * hoof-print floor, torch pillars, horse-skull totems, twisted balete trees and bones.
 * Uses the small drawing helpers of {@link Scenery}.
 */
public final class LairScenery {
    private LairScenery() { }

    private static Color c(int r, int g, int b) { return Scenery.c(r, g, b); }

    // ------------------------------------------------------------------ sky and hills
    public static void paintSky(Graphics2D g, int vw) {
        double mx = vw * 0.5, my = 44;
        Scenery.halo(g, mx, my, 20, c(255, 150, 60), 5, 8);                       // huge amber moon
        Scenery.ell(g, c(255, 196, 110), mx, my, 20, 20);
        Scenery.ell(g, c(236, 150, 76), mx - 6, my - 5, 5, 4);
        Scenery.ell(g, c(236, 150, 76), mx + 7, my + 5, 6, 5);
        Scenery.ell(g, c(255, 222, 150), mx + 4, my - 8, 3, 2);
        for (int k = 0; k < 3; k++) Scenery.ell(g, Scenery.alpha(c(10, 4, 14), 120), vw * (0.2 + k * 0.3), 98 + k * 6, 60, 3);   // dark cloud bands
        // a horse-headed silhouette standing in front of the moon
        Color d = c(12, 4, 12);
        Scenery.poly(g, d, mx - 10, my + 8, mx - 10, my + 4, mx - 5, my - 1, mx - 2, my - 7, mx - 1, my - 12, mx + 1, my - 7, mx + 4, my - 6,
                mx + 8, my - 2, mx + 11, my + 8, mx + 12, my + 20, mx + 2, my + 20, mx + 1, my + 12, mx - 3, my + 9, mx - 7, my + 11);
        Scenery.rect(g, Scenery.alpha(c(255, 60, 30), 240), mx - 5, my, 2, 1.2);              // one glowing eye
    }

    // ------------------------------------------------------------------ props
    public static void paintProp(Graphics2D g, double bx, double ground, int idx, List<double[]> fires) {
        Color dark = c(20, 8, 18), mid = c(46, 20, 34), hi = c(110, 56, 56), bone = c(222, 208, 176);
        switch (idx % 6) {
            case 0: {                                                                          // giant balete with hanging roots
                double h = 70 + Scenery.rnd(idx, 3, 3) * 22;
                Scenery.poly(g, dark, bx - 9, ground, bx - 4, ground - h, bx + 4, ground - h, bx + 10, ground);
                Scenery.poly(g, mid, bx - 9, ground, bx - 4, ground - h, bx - 1, ground - h, bx - 3, ground);
                Scenery.line(g, dark, bx, ground - h * 0.8, bx - 24, ground - h * 1.05, 3);
                Scenery.line(g, dark, bx, ground - h * 0.7, bx + 26, ground - h * 1.0, 3);
                for (int k = 0; k < 9; k++) {
                    double rx = bx - 22 + k * 5.5;
                    Scenery.line(g, dark, rx, ground - h * 0.98 + Math.abs(k - 4) * 1.6, rx + Math.sin(k) * 2, ground - h * 0.45 + (k % 3) * 8, 0.9);
                }
                break;
            }
            case 1: {                                                                          // stone torch pillar
                Scenery.rect(g, dark, bx - 5, ground - 34, 10, 35);
                Scenery.rect(g, mid, bx - 5, ground - 34, 3, 35);
                Scenery.rect(g, hi, bx - 6, ground - 36, 12, 2);
                Scenery.rect(g, c(60, 30, 30), bx - 7, ground - 3, 14, 4);
                fires.add(new double[] { bx, ground - 36, 7 });
                break;
            }
            case 2: {                                                                          // horse-skull totem
                Scenery.rect(g, dark, bx - 1, ground - 46, 2.4, 47);
                Scenery.ell(g, bone, bx, ground - 54, 5.5, 6);                                                     // braincase
                Scenery.poly(g, bone, bx + 2, ground - 57, bx + 14, ground - 50, bx + 14, ground - 46, bx + 3, ground - 48);   // long snout
                Scenery.poly(g, c(170, 152, 122), bx + 3, ground - 50, bx + 14, ground - 48, bx + 14, ground - 46, bx + 3, ground - 48);
                Scenery.poly(g, bone, bx - 3, ground - 58, bx - 5, ground - 67, bx, ground - 60);                  // ears
                Scenery.poly(g, bone, bx + 1, ground - 59, bx + 3, ground - 67, bx + 4, ground - 59);
                Scenery.ell(g, c(10, 4, 8), bx + 1, ground - 54, 2.2, 2);
                Scenery.ell(g, Scenery.alpha(c(255, 50, 30), 240), bx + 1, ground - 54, 1.0, 1.0);                 // glowing red eye
                Scenery.halo(g, bx + 1, ground - 54, 2.2, c(255, 60, 30), 14, 4);
                Scenery.rect(g, c(10, 4, 8), bx + 12, ground - 49, 1.2, 1.2);                                      // nostril
                break;
            }
            case 3: {                                                                          // bone pile with ribs
                Scenery.ell(g, c(30, 14, 22), bx, ground, 16, 4);
                for (int k = 0; k < 5; k++) Scenery.line(g, bone, bx - 10 + k * 3.2, ground - 1, bx - 8 + k * 3.2, ground - 9 - (k % 2) * 3, 1.1);
                Scenery.line(g, bone, bx - 12, ground - 2, bx + 12, ground - 2, 1.4);
                Scenery.ell(g, bone, bx + 13, ground - 2.4, 2.8, 2.3);
                break;
            }
            case 4: {                                                                          // twisted dead tree
                double h = 48 + Scenery.rnd(idx, 5, 5) * 20;
                Scenery.line(g, dark, bx, ground, bx + 2, ground - h * 0.5, 3.4);
                Scenery.line(g, dark, bx + 2, ground - h * 0.5, bx - 8, ground - h, 2.2);
                Scenery.line(g, dark, bx + 2, ground - h * 0.6, bx + 14, ground - h * 0.95, 2.0);
                Scenery.line(g, dark, bx - 8, ground - h, bx - 14, ground - h - 6, 1.2);
                Scenery.line(g, dark, bx + 14, ground - h * 0.95, bx + 20, ground - h * 0.95 - 8, 1.2);
                Scenery.line(g, mid, bx - 1, ground, bx + 1, ground - h * 0.5, 1);
                break;
            }
            default: {                                                                         // ring of standing stones
                for (int k = 0; k < 5; k++) {
                    double sx = bx - 16 + k * 8, sh = 14 + (k % 3) * 6;
                    Scenery.poly(g, dark, sx - 3, ground, sx - 2, ground - sh, sx + 2, ground - sh + 2, sx + 3, ground);
                    Scenery.rect(g, mid, sx - 3, ground - sh * 0.5, 1.2, sh * 0.5);
                    Scenery.rect(g, Scenery.alpha(c(255, 110, 40), 160), sx - 0.5, ground - sh * 0.7, 1, 4);      // glowing rune
                }
            }
        }
    }

    // ------------------------------------------------------------------ tiles
    /** One solid tile. floor = part of the arena ground, otherwise a floating stone ledge. */
    public static void paintTile(Graphics2D g, int cc, int r, double x, double y, boolean top, boolean bottom, boolean left, boolean right, boolean floor) {
        final int T = Level.TILE;
        Color base = floor ? c(74, 34, 30) : c(88, 62, 72);
        g.setColor(Scenery.mix(base, Color.BLACK, 0.25));
        g.fill(new Rectangle2D.Double(x, y, T, T));
        for (int band = 0; band < 4; band++) {                                              // brick courses
            double by = y + band * 4, off = (band % 2) * 4;
            for (int b = -1; b < 3; b++) {
                double bxp = x + off + b * 8;
                double x0 = Math.max(x, bxp), x1 = Math.min(x + T, bxp + 8);
                if (x1 <= x0) continue;
                Color bc = Scenery.mix(base, Scenery.rnd(cc * 3 + b, r * 5 + band, 7) < 0.5 ? Color.BLACK : Color.WHITE, 0.06 + 0.1 * Scenery.rnd(cc + b, r + band, 8));
                g.setColor(bc);
                g.fill(new Rectangle2D.Double(x0, by + 0.6, x1 - x0 - 0.6, 3.2));
                g.setColor(Scenery.alpha(Color.WHITE, 22));
                g.fill(new Rectangle2D.Double(x0, by + 0.6, x1 - x0 - 0.6, 0.6));
            }
        }
        if (floor) {                                                                        // glowing cracks in the packed earth
            if (Scenery.rnd(cc, r, 61) < 0.35) {
                double px = x + 2 + Scenery.rnd(cc, r, 62) * 11, py = y + 4;
                for (int seg = 0; seg < 3; seg++) {
                    double nx = px + (Scenery.rnd(cc, r, 64 + seg) - 0.5) * 6, ny = py + 3;
                    Scenery.line(g, Scenery.alpha(c(255, 90, 30), 70), px, py, nx, ny, 2);
                    Scenery.line(g, c(255, 130 + seg * 25, 50), px, py, nx, ny, 0.7);
                    px = nx; py = ny;
                }
            }
        } else if (Scenery.rnd(cc, r, 71) < 0.22) {                                         // carved skull inset in a ledge
            Scenery.ell(g, c(206, 192, 164), x + 8, y + 7, 2.6, 2.3);
            Scenery.rect(g, c(16, 6, 10), x + 6.6, y + 6.4, 1.1, 1.1);
            Scenery.rect(g, c(16, 6, 10), x + 8.3, y + 6.4, 1.1, 1.1);
        }
        if (left)  { g.setColor(new Color(0, 0, 0, 90)); g.fill(new Rectangle2D.Double(x, y, 1.2, T)); }
        if (right) { g.setColor(new Color(0, 0, 0, 90)); g.fill(new Rectangle2D.Double(x + T - 1.2, y, 1.2, T)); }
        if (bottom) {
            g.setColor(new Color(0, 0, 0, 110)); g.fill(new Rectangle2D.Double(x, y + T - 2.5, T, 2.5));
            g.setColor(c(40, 18, 22));                                                      // hanging roots
            for (int k = 0; k < 4; k++) g.fill(new Rectangle2D.Double(x + 1 + k * 4 + Scenery.rnd(cc, r, k + 90) * 2, y + T, 0.7, 2 + Scenery.rnd(cc, r, k + 95) * 5));
        }
        if (top) topDecor(g, cc, r, x, y, floor);
    }

    private static void topDecor(Graphics2D g, int cc, int r, double x, double y, boolean floor) {
        final int T = Level.TILE;
        g.setColor(c(150, 84, 52)); g.fill(new Rectangle2D.Double(x, y, T, 2.4));              // dry dusty top
        g.setColor(c(224, 140, 70)); g.fill(new Rectangle2D.Double(x, y, T, 0.8));
        for (int k = 0; k < 8; k++) {                                                          // dead grass tufts
            double bx = x + k * 2 + Scenery.rnd(cc, r, k + 120) * 1.2, hgt = 1 + Scenery.rnd(cc, r, k + 140) * 2.2;
            g.setColor(k % 2 == 0 ? c(120, 70, 40) : c(80, 40, 30));
            g.fill(new Rectangle2D.Double(bx, y - hgt, 0.6, hgt + 0.4));
        }
        double roll = Scenery.rnd(cc, r, 150), fx = x + 3 + Scenery.rnd(cc, r, 151) * 9;
        if (floor && roll < 0.28) {                                                           // hoof print
            g.setColor(c(46, 20, 20));
            g.fill(new Rectangle2D.Double(fx - 2, y - 1, 1.6, 1.2)); g.fill(new Rectangle2D.Double(fx + 0.6, y - 1, 1.6, 1.2));
            g.fill(new Rectangle2D.Double(fx - 1.2, y - 0.4, 2.8, 0.7));
        } else if (roll < 0.14) {                                                             // little skull
            Scenery.ell(g, c(214, 200, 170), fx, y - 1.6, 1.7, 1.5);
            Scenery.rect(g, c(14, 6, 10), fx - 1, y - 2.2, 0.8, 0.8); Scenery.rect(g, c(14, 6, 10), fx + 0.2, y - 2.2, 0.8, 0.8);
        } else if (roll < 0.4) {                                                              // embers
            g.setColor(c(255, 150, 50)); g.fill(new Rectangle2D.Double(fx, y - 0.6, 1.5, 0.9));
            g.setColor(c(255, 214, 110)); g.fill(new Ellipse2D.Double(fx + 0.4, y - 1.0, 0.8, 0.6));
        }
    }
}

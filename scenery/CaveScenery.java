package sugilanon.scenery;

import sugilanon.world.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * Scenery of theme 7, the Crystal Cave (level 2): a dark cavern with glowing crystals and mushrooms, hanging stalactites,
 * rock walls, shafts of cold light, dripping water and bones of unlucky travellers.
 * Uses the small drawing helpers of {@link Scenery}.
 */
final class CaveScenery {
    private CaveScenery() { }

    private static Color c(int r, int g, int b) { return Scenery.c(r, g, b); }

    // ------------------------------------------------------------------ the cave wall behind everything
    static void paintSky(Graphics2D g, int vw, int vh) {
        for (int k = 0; k < 9; k++) {                                                         // rock strata, soft horizontal bands
            double y = 30 + k * 17 + Scenery.rnd(k, 1, 71) * 6;
            Scenery.ell(g, Scenery.alpha(c(0, 4, 10), 70), vw * (0.15 + 0.7 * Scenery.rnd(k, 2, 71)), y, vw * 0.5, 4 + k % 3);
        }
        double[][] shafts = { { 0.22, 1.0 }, { 0.68, 0.8 } };                                  // cold light falling through holes in the roof
        for (double[] s : shafts) {
            double x = vw * s[0];
            for (int k = 0; k < 3; k++) Scenery.poly(g, Scenery.alpha(c(150, 210, 255), 7 + k * 3), x - 6 - k * 3, 0, x + 6 + k * 3, 0, x + 36 + k * 5, vh, x - 14 - k * 5, vh);
        }
        for (int i = 0; i < 14; i++) {                                                         // far-away glowing crystals in the dark
            double x = vw * Scenery.rnd(i, 3, 72), y = 60 + Scenery.rnd(i, 4, 72) * 90;
            Color cc = i % 3 == 0 ? c(120, 220, 255) : i % 3 == 1 ? c(190, 140, 255) : c(110, 255, 200);
            Scenery.halo(g, x, y, 2.5, cc, 9, 5);
            Scenery.poly(g, Scenery.alpha(cc, 190), x - 1, y + 3, x, y - 4, x + 1.2, y + 3);
        }
        for (int i = 0; i < 12; i++) {                                                         // stalactites hanging from the roof
            double x = (i + Scenery.rnd(i, 5, 73)) * vw / 12.0, h = 10 + Scenery.rnd(i, 6, 73) * 26, w = 3 + Scenery.rnd(i, 7, 73) * 5;
            Scenery.poly(g, c(8, 12, 22), x - w, -4, x + w, -4, x + w * 0.2, h);
            Scenery.poly(g, Scenery.alpha(c(70, 100, 130), 90), x - w, -4, x - w * 0.2, -4, x - w * 0.1, h * 0.8);
        }
    }

    // ------------------------------------------------------------------ props standing on the floor
    static void paintProp(Graphics2D g, double bx, double ground, int idx, List<double[]> fires) {
        Color dark = c(10, 16, 28), mid = c(26, 38, 58), hi = c(80, 110, 140), bone = c(214, 206, 184);
        switch (idx % 6) {
            case 0: {                                                                          // stalagmite cluster
                for (int k = 0; k < 4; k++) {
                    double sx = bx - 12 + k * 8, h = 22 + Scenery.rnd(idx, k, 74) * 34, w = 3.5 + Scenery.rnd(idx, k, 75) * 3;
                    Scenery.poly(g, dark, sx - w, ground, sx - w * 0.15, ground - h, sx + w * 0.4, ground - h * 0.9, sx + w, ground);
                    Scenery.poly(g, mid, sx - w, ground, sx - w * 0.15, ground - h, sx - w * 0.1, ground - h * 0.4, sx - w * 0.5, ground);
                    Scenery.rect(g, Scenery.alpha(hi, 120), sx - w * 0.15, ground - h, 0.8, 3);
                }
                break;
            }
            case 1: case 4: {                                                                  // glowing crystal cluster
                Color cc = idx % 2 == 0 ? c(110, 210, 255) : c(190, 130, 255);
                Scenery.halo(g, bx, ground - 14, 12, cc, 6, 7);
                for (int k = 0; k < 5; k++) {
                    double sx = bx - 10 + k * 5, h = 14 + Scenery.rnd(idx, k, 76) * 24, w = 2.2 + Scenery.rnd(idx, k, 77) * 2;
                    Scenery.poly(g, Scenery.mix(cc, Color.BLACK, 0.45), sx - w, ground, sx - w * 0.3, ground - h, sx + w * 0.7, ground - h * 0.85, sx + w, ground);
                    Scenery.poly(g, cc, sx - w, ground, sx - w * 0.3, ground - h, sx - w * 0.2, ground - h * 0.3, sx - w * 0.6, ground);
                    Scenery.rect(g, Scenery.mix(cc, Color.WHITE, 0.7), sx - w * 0.3, ground - h, 0.7, 2.4);
                }
                break;
            }
            case 2: {                                                                          // glowing mushroom patch
                for (int k = 0; k < 6; k++) {
                    double sx = bx - 15 + k * 6, h = 6 + Scenery.rnd(idx, k, 78) * 12;
                    Color cap = new Color[] { c(80, 240, 220), c(150, 110, 255), c(120, 255, 170) }[k % 3];
                    Scenery.halo(g, sx, ground - h, 4, cap, 8, 4);
                    Scenery.rect(g, c(150, 180, 190), sx - 0.7, ground - h, 1.4, h);
                    Scenery.ell(g, cap, sx, ground - h, 4, 2.6);
                    Scenery.ell(g, Scenery.mix(cap, Color.WHITE, 0.6), sx - 1, ground - h - 0.8, 1.3, 0.8);
                }
                break;
            }
            case 3: {                                                                          // pillar where a stalactite met a stalagmite
                double w = 7 + Scenery.rnd(idx, 1, 79) * 4;
                Scenery.rect(g, dark, bx - w, ground - 150, w * 2, 151);
                Scenery.poly(g, dark, bx - w * 1.7, ground, bx - w, ground - 24, bx + w, ground - 24, bx + w * 1.7, ground);
                Scenery.rect(g, mid, bx - w, ground - 150, w * 0.6, 151);
                for (int k = 0; k < 4; k++) Scenery.line(g, Scenery.alpha(c(0, 0, 0), 120), bx - w + 1, ground - 120 + k * 28, bx + w - 2, ground - 108 + k * 28, 0.8);
                break;
            }
            default: {                                                                         // remains of a traveller and a lantern still burning
                Scenery.ell(g, c(18, 24, 36), bx, ground, 16, 3.4);
                Scenery.ell(g, bone, bx - 6, ground - 3.4, 3.2, 2.8);
                Scenery.rect(g, c(10, 12, 20), bx - 7.4, ground - 4, 1.3, 1.3); Scenery.rect(g, c(10, 12, 20), bx - 5.2, ground - 4, 1.3, 1.3);
                for (int k = 0; k < 4; k++) Scenery.line(g, bone, bx - 2 + k * 2.6, ground - 1, bx - 1 + k * 2.6, ground - 6, 1.0);
                Scenery.rect(g, c(70, 48, 30), bx + 9, ground - 10, 4, 10);                                  // rusty lantern
                Scenery.rect(g, c(255, 190, 80), bx + 10, ground - 8, 2, 5);
                fires.add(new double[] { bx + 11, ground - 9, 3 });
            }
        }
    }

    // ------------------------------------------------------------------ tiles
    /** One solid tile of cave rock. ceiling = the roof of the cave (it grows stalactites underneath). */
    static void paintTile(Graphics2D g, int cc, int r, double x, double y, boolean top, boolean bottom, boolean left, boolean right) {
        final int T = Level.TILE;
        double depth = Math.min(1.0, r / 10.0);
        Color base = Scenery.mix(c(70, 78, 98), c(34, 38, 52), depth * 0.7);
        g.setColor(base);
        g.fill(new Rectangle2D.Double(x, y, T, T));
        for (int k = 0; k < 7; k++) {                                                        // chunky rock texture
            double px = x + Scenery.rnd(cc, r, k + 10) * 13, py = y + Scenery.rnd(cc, r, k + 30) * 13, w = 2 + Scenery.rnd(cc, r, k + 50) * 5, h = 1.5 + Scenery.rnd(cc, r, k + 70) * 3;
            g.setColor(Scenery.mix(base, k % 2 == 0 ? Color.BLACK : Color.WHITE, 0.12 + 0.1 * Scenery.rnd(cc, r, k + 90)));
            g.fill(new Rectangle2D.Double(px, py, w, h));
        }
        if (Scenery.rnd(cc, r, 55) < 0.3) {                                                  // a glowing vein of crystal in the rock
            Color v = Scenery.rnd(cc, r, 56) < 0.5 ? c(110, 210, 255) : c(190, 130, 255);
            double px = x + 3 + Scenery.rnd(cc, r, 57) * 9, py = y + 2;
            for (int s = 0; s < 3; s++) {
                double nx = px + (Scenery.rnd(cc, r, 58 + s) - 0.5) * 6, ny = py + 3.5;
                Scenery.line(g, Scenery.alpha(v, 70), px, py, nx, ny, 2);
                Scenery.line(g, v, px, py, nx, ny, 0.7);
                px = nx; py = ny;
            }
        }
        if (left)  { g.setColor(new Color(0, 0, 0, 90)); g.fill(new Rectangle2D.Double(x, y, 1.2, T)); }
        if (right) { g.setColor(new Color(0, 0, 0, 90)); g.fill(new Rectangle2D.Double(x + T - 1.2, y, 1.2, T)); }
        if (bottom) {
            g.setColor(new Color(0, 0, 0, 110)); g.fill(new Rectangle2D.Double(x, y + T - 2.5, T, 2.5));
            for (int k = 0; k < 3; k++) {                                                    // stalactites / dripping rock under ledges
                double sx = x + 2 + k * 5 + Scenery.rnd(cc, r, k + 95) * 2, h = 3 + Scenery.rnd(cc, r, k + 99) * 7, w = 1.6 + Scenery.rnd(cc, r, k + 103);
                Scenery.poly(g, Scenery.mix(base, Color.BLACK, 0.3), sx - w, y + T - 1, sx + w, y + T - 1, sx, y + T + h);
                Scenery.rect(g, Scenery.alpha(c(190, 230, 255), 110), sx - 0.2, y + T - 1, 0.5, h * 0.6);
            }
        }
        if (top) topDecor(g, cc, r, x, y);
    }

    private static void topDecor(Graphics2D g, int cc, int r, double x, double y) {
        final int T = Level.TILE;
        g.setColor(c(58, 70, 92)); g.fill(new Rectangle2D.Double(x, y, T, 2.2));
        g.setColor(c(120, 150, 186)); g.fill(new Rectangle2D.Double(x, y, T, 0.8));
        for (int k = 0; k < 4; k++) {                                                        // damp moss
            double mx = x + Scenery.rnd(cc, r, k + 120) * 13;
            g.setColor(Scenery.alpha(c(50, 130, 120), 150));
            g.fill(new Ellipse2D.Double(mx, y - 0.8, 2 + Scenery.rnd(cc, r, k + 130) * 3, 1.6));
        }
        double roll = Scenery.rnd(cc, r, 150), fx = x + 3 + Scenery.rnd(cc, r, 151) * 9;
        if (roll < 0.16) {                                                                   // small glowing crystals on the floor
            Color k = Scenery.rnd(cc, r, 152) < 0.5 ? c(120, 220, 255) : c(200, 150, 255);
            Scenery.halo(g, fx, y - 2, 2, k, 14, 4);
            Scenery.poly(g, k, fx - 1, y, fx - 0.3, y - 4.5, fx + 0.8, y);
            Scenery.poly(g, Scenery.mix(k, Color.WHITE, 0.5), fx - 1, y, fx - 0.3, y - 4.5, fx - 0.3, y);
            Scenery.poly(g, Scenery.mix(k, Color.BLACK, 0.3), fx + 0.6, y, fx + 1.8, y - 2.6, fx + 2.6, y);
        } else if (roll < 0.28) {                                                            // a tiny glowing mushroom
            Color cap = Scenery.rnd(cc, r, 153) < 0.5 ? c(90, 240, 220) : c(160, 120, 255);
            Scenery.halo(g, fx, y - 2.4, 2, cap, 14, 3);
            Scenery.rect(g, c(200, 220, 225), fx - 0.4, y - 2.2, 0.8, 2.2);
            Scenery.ell(g, cap, fx, y - 2.6, 2, 1.3);
        } else if (roll < 0.34) {                                                            // pebbles
            Scenery.ell(g, c(100, 110, 130), fx, y - 0.6, 1.4, 0.8);
            Scenery.ell(g, c(80, 90, 110), fx + 2.4, y - 0.4, 1, 0.6);
        }
    }
}

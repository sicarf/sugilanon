package sugilanon.scenery;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * The ANIMATED parts of the scenery: twinkling stars, drifting clouds, bats, sunbeams, butterflies, flames and smoke.
 * Everything is calculated from the time counter, so nothing can get stuck.
 */
public final class SceneryEffects {
    private SceneryEffects() { }

    private static final Color[] FOG = {
        new Color(222, 242, 206), new Color(255, 240, 190), new Color(255, 226, 246),
        new Color(255, 160, 120), new Color(150, 190, 210), new Color(150, 40, 30), new Color(150, 60, 50), new Color(60, 110, 150)
    };
    private static final Color[][] CLOUD = {           // body, shadow
        { new Color(255, 255, 255, 205), new Color(196, 222, 255, 205) },
        { new Color(255, 250, 226, 190), new Color(255, 224, 168, 190) },
        { new Color(255, 228, 248, 190), new Color(212, 168, 238, 190) },
        { new Color(255, 170, 120, 170), new Color(120, 50, 112, 170) }
    };

    private static double mod(double v, double m) { return ((v % m) + m) % m; }

    // ================================================================== in the sky
    public static void drawSkyLife(Graphics2D g, int th, double camX, int vw, int vh, long t) {
        int stars = th == 2 ? 22 : th == 3 ? 34 : th == 4 ? 80 : th == 5 ? 26 : th == 6 ? 46 : 0;
        for (int i = 0; i < stars; i++) {
            double x = (i * 97 + (i * i) % 31 * 13) % vw, y = (i * 53) % (vh * (th == 3 ? 0.3 : 0.5));
            double tw = 0.35 + 0.65 * (Math.sin(t * 0.045 + i * 1.7) + 1) / 2;
            double size = i % 9 == 0 ? 1.3 : i % 3 == 0 ? 0.8 : 0.5;
            g.setColor(new Color(255, th == 5 ? 220 : 255, th == 5 ? 210 : 255, (int) ((th == 3 ? 150 : 200) * tw)));
            g.fill(new Rectangle2D.Double(x, y, size, size));
            if (i % 9 == 0 && th != 3) {
                g.setColor(new Color(255, 255, 255, (int) (110 * tw)));
                g.fill(new Rectangle2D.Double(x - 1.2, y + 0.4, 3.8, 0.5));
                g.fill(new Rectangle2D.Double(x + 0.4, y - 1.2, 0.5, 3.8));
            }
        }
        if (th == 2 || th == 3) {                                                   // drifting clouds
            for (int i = 0; i < 5; i++) {
                double x = mod(i * 97 + t * (0.03 + (i % 3) * 0.015) - camX * 0.04, vw + 170) - 85;
                double y = 12 + (i * 23) % 52 + (th == 3 ? 20 : 0);
                cloud(g, x, y, 0.8 + (i % 3) * 0.35, CLOUD[th]);
            }
        }
        if (th == 4) {                                                              // cold lightning, and crows crossing the pale moon
            long ph = t % 600;
            if (ph < 16 && (ph < 4 || (ph > 8 && ph < 12))) {
                g.setColor(new Color(190, 215, 255, 64));
                g.fill(new Rectangle2D.Double(-4, -4, vw + 8, vh + 8));
                double bx = vw * 0.2 + ((t / 600) * 71) % (vw * 0.6), by = 0;
                for (int s = 0; s < 8; s++) {
                    double nx = bx + (((s * 41 + t / 600 * 13) % 19) - 9), ny = by + 12 + (s % 3) * 4;
                    Scenery.line(g, new Color(235, 245, 255, 230), bx, by, nx, ny, 0.9);
                    bx = nx; by = ny;
                }
            }
            for (int i = 0; i < 3; i++) {
                double x = mod(t * (0.6 + i * 0.15) + i * 130, vw + 60) - 30, y = 26 + i * 18 + Math.sin(t * 0.07 + i) * 4, flap = Math.sin(t * 0.35 + i * 2);
                g.setColor(new Color(6, 8, 12));
                Scenery.poly(g, new Color(6, 8, 12), x, y, x - 5, y - 2.2 - flap * 2, x - 2.4, y + 0.6, x + 0.4, y + 1.4);
                Scenery.poly(g, new Color(6, 8, 12), x, y, x + 5, y - 2.2 - flap * 2, x + 2.4, y + 0.6, x - 0.4, y + 1.4);
                Scenery.ell(g, new Color(6, 8, 12), x, y + 0.6, 1.6, 1.3);
            }
        }
        if (th == 5) {                                                              // the blood moon throbs, and red lightning cracks the sky
            double beat = 0.5 + 0.5 * Math.sin(t * 0.05);
            for (int k = 3; k >= 1; k--) Scenery.ell(g, Scenery.alpha(new Color(220, 20, 20), (int) (6 + 6 * beat) + (3 - k) * 3), vw * 0.5, 64, 36 + k * 7 + beat * 4, 36 + k * 7 + beat * 4);
            long ph = t % 430;
            if (ph < 14) {
                boolean on = ph < 4 || (ph > 7 && ph < 11);
                if (on) {
                    g.setColor(new Color(255, 70, 50, 70));
                    g.fill(new Rectangle2D.Double(-4, -4, vw + 8, vh + 8));
                    double bx = (vw * 0.15 + ((t / 430) * 83) % (vw * 0.7)), by = 0;
                    for (int s = 0; s < 7; s++) {
                        double nx = bx + (((s * 37 + t / 430 * 11) % 17) - 8), ny = by + 14 + (s % 3) * 4;
                        Scenery.line(g, new Color(255, 230, 220, 230), bx, by, nx, ny, 0.9);
                        bx = nx; by = ny;
                    }
                }
            }
        }
        if (th == 5) {                                                              // bats across the blood moon
            for (int i = 0; i < 4; i++) {
                double x = mod(t * 0.45 * (1 + i * 0.2) + i * 90, vw + 80) - 40;
                double y = 20 + i * 15 + Math.sin(t * 0.08 + i) * 5;
                bat(g, x, y, Math.sin(t * 0.4 + i * 1.3));
            }
        }
    }

    private static void cloud(Graphics2D g, double x, double y, double s, Color[] col) {
        double[][] puffs = { { 0, 0, 10, 4 }, { 8, -3, 8, 5 }, { -8, -1, 7, 3.6 }, { 16, 0, 8, 3.4 } };
        g.setColor(col[1]);
        for (double[] p : puffs) g.fill(new Ellipse2D.Double(x + p[0] * s - p[2] * s, y + p[1] * s + 1.2 * s - p[3] * s, p[2] * s * 2, p[3] * s * 2));
        g.setColor(col[0]);
        for (double[] p : puffs) g.fill(new Ellipse2D.Double(x + p[0] * s - p[2] * s, y + p[1] * s - p[3] * s, p[2] * s * 2, p[3] * s * 2));
    }

    private static void bat(Graphics2D g, double x, double y, double flap) {
        Color dark = new Color(10, 3, 5);
        double wy = flap * 3;
        Scenery.poly(g, dark, x, y, x - 8, y - 3 - wy, x - 5, y + 1, x - 3, y + 2.5 - wy * 0.4);
        Scenery.poly(g, dark, x, y, x + 8, y - 3 - wy, x + 5, y + 1, x + 3, y + 2.5 - wy * 0.4);
        Scenery.ell(g, dark, x, y + 0.5, 1.8, 2.2);
        Scenery.poly(g, dark, x - 1.4, y - 1.6, x - 0.8, y - 3.4, x - 0.2, y - 1.6);
        Scenery.poly(g, dark, x + 1.4, y - 1.6, x + 0.8, y - 3.4, x + 0.2, y - 1.6);
    }

    // ================================================================== behind the ground
    public static void drawMidLife(Graphics2D g, int th, double camX, int vw, int vh, long t, List<double[]> propFires) {
        if (th <= 1) ForestScenery.drawRays(g, th, camX, vw, vh, t);                // shafts of golden light through the canopy
        if (th == 4) {                                                              // pairs of yellow eyes watching from the dark trees
            for (int i = 0; i < 7; i++) {
                double sx = mod(i * 97 - camX * 0.33, vw + 60) - 30, sy = 112 + (i * 13) % 26;
                if ((t / 55 + i * 7) % 11 == 0) continue;                           // blink
                for (int k = 0; k < 2; k++) {
                    g.setColor(new Color(255, 220, 80, 38)); g.fill(new Ellipse2D.Double(sx + k * 4 - 2.4, sy - 2.4, 4.8, 4.8));
                    g.setColor(new Color(255, 236, 120, 230)); g.fill(new Rectangle2D.Double(sx + k * 4 - 0.6, sy - 0.4, 1.4, 0.9));
                }
            }
        }
        if (th == 5 || th == 6 || th == 7) {
            for (int i = 0; i < propFires.size(); i++) {
                double[] f = propFires.get(i);
                double sx = f[0] - camX * 0.33;
                if (sx < -30 || sx > vw + 30) continue;
                flame(g, sx, f[1], f[2], t, i * 7 + 3, false);      // far-away flames: no glow needed
            }
        }
    }

    public static void drawFog(Graphics2D g, int th, int vw, long t) {
        for (int i = 0; i < 3; i++) {
            double x = ((t * (0.12 + i * 0.07) + i * 130) % (vw + 220)) - 110;
            g.setColor(new Color(FOG[th].getRed(), FOG[th].getGreen(), FOG[th].getBlue(), (th <= 2 ? 11 : th == 5 ? 30 : th == 4 ? 26 : 16) + i * 3));
            g.fill(new Ellipse2D.Double(x - 70, 128 + i * 9, 190, 22 + i * 3));
        }
    }

    // ================================================================== in front of the ground
    public static void drawGroundLife(Graphics2D g, int th, double camX, int vw, long t, List<double[]> groundFires) {
        if (th == 0) {                                                              // butterflies
            Color[] wings = { new Color(255, 150, 200), new Color(140, 200, 255), new Color(255, 220, 110), new Color(200, 160, 255) };
            for (int i = 0; i < 9; i++) {
                double x = mod(i * 61 + t * 0.22 * (1 + i % 3) * 0.5 + Math.sin(t * 0.04 + i) * 8, vw + 40) - 20;
                double y = 100 + (i * 17) % 44 + Math.sin(t * 0.05 + i * 2) * 8;
                double flap = Math.abs(Math.cos(t * 0.45 + i)) * 2.4 + 0.4;
                g.setColor(wings[i % wings.length]);
                g.fill(new Ellipse2D.Double(x - 2.8, y - flap * 0.8, 2.8, flap));
                g.fill(new Ellipse2D.Double(x, y - flap * 0.8, 2.8, flap));
                g.setColor(wings[(i + 1) % wings.length]);
                g.fill(new Ellipse2D.Double(x - 2, y + 0.2, 2, flap * 0.7));
                g.fill(new Ellipse2D.Double(x, y + 0.2, 2, flap * 0.7));
                g.setColor(new Color(60, 40, 50));
                g.fill(new Rectangle2D.Double(x - 0.3, y - 0.8, 0.6, 2));
            }
        }
        if (th == 5 || th == 6) {
            for (int i = 0; i < groundFires.size(); i++) {
                double[] f = groundFires.get(i);
                double sx = f[0] - camX;
                if (sx < -30 || sx > vw + 30) continue;
                smoke(g, sx, f[1], t, i);
                flame(g, sx, f[1], 7.5, t, i * 5 + 1, true);
            }
        }
    }

    private static void smoke(Graphics2D g, double x, double y, long t, int seed) {
        for (int k = 0; k < 5; k++) {
            double age = (t * 0.6 + k * 14 + seed * 9) % 70;
            g.setColor(new Color(70, 56, 58, (int) Math.max(0, 62 - age)));
            double r = 2 + age * 0.09;
            g.fill(new Ellipse2D.Double(x + Math.sin(age * 0.12 + seed) * 3 - r, y - 10 - age * 0.85 - r, r * 2, r * 2));
        }
    }

    /** A flickering flame: soft glow, red outer layer, orange middle, yellow inside, white-hot core and a few sparks. */
    public static void flame(Graphics2D g, double x, double y, double s, long t, int seed) { flame(g, x, y, s, t, seed, s > 5); }

    /** glow = also paint the soft light around the flame (only worth it for the flames near Bokbok). */
    public static void flame(Graphics2D g, double x, double y, double s, long t, int seed, boolean glow) {
        double f = 0.86 + 0.14 * Math.sin(t * 0.33 + seed) + 0.1 * Math.sin(t * 0.87 + seed * 2.3);
        double h = s * 1.9 * f, w = s * 0.82, sway = Math.sin(t * 0.2 + seed) * s * 0.18;
        if (glow) {                                                                 // soft glow (two translucent discs)
            g.setColor(new Color(255, 100, 30, 26));
            g.fill(new Ellipse2D.Double(x - s * 2.3, y - h * 0.4 - s * 2.3, s * 4.6, s * 4.6));
            g.setColor(new Color(255, 150, 50, 40));
            g.fill(new Ellipse2D.Double(x - s * 1.3, y - h * 0.4 - s * 1.3, s * 2.6, s * 2.6));
        }
        double[] scale = { 1, 0.72, 0.46, 0.22 };
        Color[] col = { new Color(235, 50, 20, 215), new Color(255, 130, 30, 235), new Color(255, 214, 90, 245), new Color(255, 250, 220) };
        for (int k = 0; k < 4; k++) {
            double sc = scale[k], hh = h * (k == 0 ? 1 : sc * 1.05), ww = w * sc, sw = sway * (1 + k * 0.4);
            Scenery.poly(g, col[k], x - ww, y, x - ww * 0.75, y - hh * 0.42, x - ww * 0.25 + sw * 0.5, y - hh * 0.78, x + sw * 1.5, y - hh,
                    x + ww * 0.3 + sw * 0.8, y - hh * 0.72, x + ww * 0.78, y - hh * 0.4, x + ww, y);
        }
        for (int k = 0; k < 2; k++) {                                               // sparks
            double age = (t * 0.7 + k * 17 + seed * 5) % 36;
            g.setColor(new Color(255, 190, 80, (int) Math.max(0, 230 - age * 6)));
            g.fill(new Rectangle2D.Double(x + Math.sin(age * 0.3 + k + seed) * s * 0.9, y - h - age * 0.55, 0.8, 0.8));
        }
    }
}

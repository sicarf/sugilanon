package sugilanon.scenery;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;

/**
 * THE AIR OF EVERY AREA: light shafts and falling leaves in the forest, drifting leaves at sunset, dripping water and glints
 * in the cave, wandering will-o'-wisps over the graves, rising embers in the lair and red ash in the final area.
 * Everything is calculated from the time counter (nothing is stored), drawn as chunky hard-edged pixels, and kept
 * small and soft so it never hides the action.
 */
public final class Atmosphere {
    private Atmosphere() { }

    private static double mod(double v, double m) { return ((v % m) + m) % m; }
    private static double rnd(int i, int k) { int h = i * 73856093 ^ k * 19349663; h ^= h >>> 13; h *= 0x5bd1e995; h ^= h >>> 15; return (h & 0xffff) / 65535.0; }
    private static void px(Graphics2D g, Color c, double x, double y, int w, int h) { g.setColor(c); g.fillRect((int) Math.round(x), (int) Math.round(y), w * 2, h * 2); }

    /** floorY is the usual ground line in game units (rows 11 x 16 minus the top row). */
    public static void draw(Graphics2D g, String pack, double camX, int vw, int vh, long t) {
        switch (pack) {
            case "forest": shafts(g, camX, vw, vh, t, new Color(255, 244, 170)); fall(g, camX, vw, vh, t, new Color(120, 170, 40), new Color(80, 130, 30), 7, 0.22, 0.12); break;
            case "sunset": fall(g, camX, vw, vh, t, new Color(120, 52, 24), new Color(176, 88, 36), 12, 0.35, 0.18); dust(g, camX, vw, vh, t, new Color(255, 170, 90, 120), 10); break;
            case "cave": drips(g, camX, vw, vh, t); glints(g, camX, vw, vh, t); break;
            case "graveyard": wisps(g, camX, vw, vh, t); break;
            case "lair": rise(g, camX, vw, vh, t, new Color(255, 150, 40), new Color(255, 210, 90), 16); break;
            default: ash(g, camX, vw, vh, t); rise(g, camX, vw, vh, t, new Color(255, 90, 40), new Color(255, 160, 60), 10); break;
        }
    }

    /** Slanted shafts of sunlight: two soft bands each, slowly breathing. */
    private static void shafts(Graphics2D g, double camX, int vw, int vh, long t, Color c) {
        for (int i = 0; i < 4; i++) {
            double x = mod(i * 97 + 30 - camX * 0.45, vw + 160) - 80;
            double breath = 0.6 + 0.4 * Math.sin(t * 0.012 + i * 1.7);
            for (int band = 0; band < 2; band++) {
                int w = band == 0 ? 30 : 14, a = (int) ((band == 0 ? 30 : 34) * breath);
                Polygon p = new Polygon();
                p.addPoint((int) x, -2); p.addPoint((int) x + w, -2); p.addPoint((int) x + w - 70, vh); p.addPoint((int) x - 70, vh);
                g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), a));
                g.fillPolygon(p);
                x += band == 0 ? 8 : 0;
            }
        }
    }

    /** Leaves tumbling down, swaying sideways (2 pixels each, two shades). */
    private static void fall(Graphics2D g, double camX, int vw, int vh, long t, Color a, Color b, int n, double speed, double drift) {
        for (int i = 0; i < n; i++) {
            double par = 0.7 + rnd(i, 1) * 0.5;
            double x = mod(rnd(i, 2) * (vw + 40) - camX * par - t * drift + Math.sin(t * 0.03 + i) * 6, vw + 40) - 20;
            double y = mod(rnd(i, 3) * (vh + 20) + t * speed * (0.6 + rnd(i, 4)), vh + 20) - 10;
            px(g, i % 2 == 0 ? a : b, x, y, 2, 1);
            px(g, i % 2 == 0 ? b : a, x + 1, y + 1, 1, 1);
        }
    }

    /** A few warm motes floating slowly across the view. */
    private static void dust(Graphics2D g, double camX, int vw, int vh, long t, Color c, int n) {
        for (int i = 0; i < n; i++) {
            double x = mod(rnd(i, 5) * (vw + 30) - camX * 0.9 - t * 0.2, vw + 30) - 15;
            double y = 60 + rnd(i, 6) * 90 + Math.sin(t * 0.02 + i * 2) * 4;
            px(g, c, x, y, 1, 1);
        }
    }

    /** Water dripping from the stalactites onto the floor, with a tiny splash. */
    private static void drips(Graphics2D g, double camX, int vw, int vh, long t) {
        for (int i = 0; i < 6; i++) {
            double x = mod(rnd(i, 7) * (vw + 60) - camX * 1.0, vw + 60) - 30;
            double period = 150 + rnd(i, 8) * 120, ph = mod(t + rnd(i, 9) * period, period);
            double fallT = 38;
            double top = 28, floor = 158;
            if (ph < fallT) {
                double y = top + (floor - top) * (ph / fallT) * (ph / fallT);
                px(g, new Color(160, 210, 255, 220), x, y, 1, 3);
                px(g, new Color(230, 245, 255, 220), x, y, 1, 1);
            } else if (ph < fallT + 14) {
                int r = (int) ((ph - fallT) / 3) + 1;
                Color c = new Color(170, 215, 255, (int) (200 - (ph - fallT) * 13));
                px(g, c, x - r, floor - (r > 2 ? 2 : 1), 1, 1); px(g, c, x + r, floor - (r > 2 ? 2 : 1), 1, 1); px(g, c, x, floor - r, 1, 1);
            }
            if (ph < 6) px(g, new Color(190, 225, 255, 200), x, top - 2 + ph / 2, 1, 2);       // the bead swelling at the tip
        }
    }

    /** Twinkling crosses of light on the crystals. */
    private static void glints(Graphics2D g, double camX, int vw, int vh, long t) {
        for (int i = 0; i < 9; i++) {
            double x = mod(rnd(i, 10) * (vw + 80) - camX * 0.7, vw + 80) - 40, y = 60 + rnd(i, 11) * 90;
            double s = Math.sin(t * 0.05 + i * 2.3);
            if (s < 0.55) continue;
            Color c = i % 2 == 0 ? new Color(220, 245, 255, 235) : new Color(255, 200, 250, 235);
            px(g, c, x, y, 1, 1);
            if (s > 0.8) { px(g, c, x - 2, y, 1, 1); px(g, c, x + 2, y, 1, 1); px(g, c, x, y - 2, 1, 1); px(g, c, x, y + 2, 1, 1); }
        }
    }

    /** Pale green will-o'-the-wisps bobbing about with a short fading trail. */
    private static void wisps(Graphics2D g, double camX, int vw, int vh, long t) {
        for (int i = 0; i < 5; i++) {
            double par = 0.8 + rnd(i, 12) * 0.3;
            for (int k = 0; k < 5; k++) {
                double tt = t - k * 4;
                double x = mod(rnd(i, 13) * (vw + 100) - camX * par + Math.sin(tt * 0.017 + i * 3) * 24, vw + 100) - 50;
                double y = 90 + rnd(i, 14) * 55 + Math.sin(tt * 0.031 + i) * 9;
                int a = k == 0 ? 235 : 150 - k * 28;
                Color c = k == 0 ? new Color(190, 255, 200, a) : new Color(90, 230, 150, a);
                if (k == 0) { px(g, new Color(90, 230, 150, 60), x - 3, y - 3, 4, 4); px(g, new Color(90, 230, 150, 110), x - 1, y - 1, 2, 2); }
                px(g, c, x, y, 1, 1);
            }
        }
    }

    /** Embers drifting up from below, flickering from yellow to orange. */
    private static void rise(Graphics2D g, double camX, int vw, int vh, long t, Color a, Color b, int n) {
        for (int i = 0; i < n; i++) {
            double par = 0.9 + rnd(i, 15) * 0.4;
            double life = 150 + rnd(i, 16) * 150, ph = mod(t + rnd(i, 17) * life, life) / life;
            double x = mod(rnd(i, 18) * (vw + 40) - camX * par, vw + 40) - 20 + Math.sin(ph * 12 + i) * 5;
            double y = vh - 6 - ph * (vh - 20);
            int al = (int) (255 * Math.min(1, (1 - ph) * 2.2));
            Color c = (t / 6 + i) % 4 < 2 ? a : b;
            px(g, new Color(c.getRed(), c.getGreen(), c.getBlue(), al), x, y, 1, 1);
            if (i % 3 == 0) px(g, new Color(c.getRed(), c.getGreen(), c.getBlue(), al / 3), x, y + 1, 1, 1);
        }
    }

    /** Slanted ash and red rain streaks falling through the sky of the final area. */
    private static void ash(Graphics2D g, double camX, int vw, int vh, long t) {
        for (int i = 0; i < 26; i++) {
            double par = 0.8 + rnd(i, 19) * 0.6, sp = 0.9 + rnd(i, 20) * 0.8;
            double x = mod(rnd(i, 21) * (vw + 60) - camX * par - t * 0.35 * sp, vw + 60) - 30;
            double y = mod(rnd(i, 22) * (vh + 30) + t * 1.4 * sp, vh + 30) - 15;
            Color c = i % 4 == 0 ? new Color(255, 120, 100, 110) : new Color(70, 20, 20, 150);
            px(g, c, x, y, 1, 2); px(g, c, x - 1, y + 2, 1, 1);
        }
    }
}

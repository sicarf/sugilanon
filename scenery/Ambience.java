package sugilanon.scenery;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

/**
 * The floating life in the air of every area:
 * 0 golden pollen, 1 fairy lights, 2 falling petals and sparkles, 3 a swarm of fireflies,
 * 4 ghostly wisps, 5 rising embers and falling ash.
 * Everything is calculated from the time counter, so it can never get stuck.
 */
public final class Ambience {
    private Ambience() { }

    public static void draw(Graphics2D g, int theme, double camX, int vw, int vh, long t) {
        if (theme == 5) bloodRain(g, camX, vw, vh, t);
        if (theme <= 1) ForestScenery.drawForeground(g, theme, vw, vh, t);
        int count = theme == 3 ? 54 : theme == 5 || theme == 6 || theme == 7 ? 44 : theme == 4 ? 52 : 34;
        double span = vw + 60;
        for (int i = 0; i < count; i++) {
            double depth = 0.45 + (i % 4) * 0.18;                          // nearer ones move more with the camera
            double pulse = 0.5 + 0.5 * Math.sin(t * 0.06 + i * 1.9);
            double x, y;
            switch (theme) {
                case 0: {                                                  // golden pollen drifting up
                    double sp = 0.12 + (i % 4) * 0.06;
                    y = vh - ((t * sp + i * 29) % (vh + 10));
                    x = mod(i * 47 + Math.sin(t * 0.02 + i) * 10 - camX * depth, span) - 30;
                    g.setColor(new Color(255, 244, 170, (int) (60 + 150 * pulse)));
                    g.fill(new Rectangle2D.Double(x, y, 1, 1));
                    if (i % 5 == 0) {
                        g.setColor(new Color(255, 250, 200, (int) (80 * pulse)));
                        g.fill(new Rectangle2D.Double(x - 1.2, y + 0.3, 3.4, 0.4));
                        g.fill(new Rectangle2D.Double(x + 0.3, y - 1.2, 0.4, 3.4));
                    }
                    break;
                }
                case 1: {                                                  // coloured fairy lights
                    y = vh * 0.25 + (i * 43) % (vh * 0.65) + Math.sin(t * 0.03 + i * 2.1) * 8;
                    x = mod(i * 67 + Math.cos(t * 0.025 + i) * 14 - camX * depth, span) - 30;
                    Color[] pal = { new Color(120, 240, 255), new Color(255, 150, 220), new Color(255, 236, 140), new Color(190, 150, 255) };
                    Color c = pal[i % pal.length];
                    g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (12 + 26 * pulse)));
                    g.fill(new Ellipse2D.Double(x - 3.4, y - 3.4, 6.8, 6.8));
                    g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (130 + 110 * pulse)));
                    g.fill(new Ellipse2D.Double(x - 0.7, y - 0.7, 1.4, 1.4));
                    break;
                }
                case 2: {                                                  // pink and cyan petals + twinkling sparkles
                    if (i % 3 == 0) {
                        y = mod(i * 31 + t * 0.07, vh);
                        x = mod(i * 59 - camX * depth, span) - 30;
                        g.setColor(new Color(255, 255, 255, (int) (40 + 200 * pulse)));
                        g.fill(new Rectangle2D.Double(x, y, 0.9, 0.9));
                        g.fill(new Rectangle2D.Double(x - 1, y + 0.2, 2.9, 0.4));
                        g.fill(new Rectangle2D.Double(x + 0.2, y - 1, 0.4, 2.9));
                    } else {
                        y = mod(i * 41 + t * (0.25 + (i % 3) * 0.1), vh + 20) - 10;
                        x = mod(i * 61 + Math.sin(t * 0.04 + i) * 14 - camX * depth, span) - 30;
                        g.setColor(i % 2 == 0 ? new Color(255, 170, 205, 210) : new Color(150, 235, 255, 200));
                        g.fill(new Ellipse2D.Double(x, y, 1.9, 1.0));
                    }
                    break;
                }
                case 3: {                                                  // a swarm of warm fireflies
                    y = vh * 0.3 + (i * 43) % (vh * 0.62) + Math.sin(t * 0.03 + i * 2.1) * 8;
                    x = mod(i * 67 + Math.cos(t * 0.025 + i) * 14 + t * 0.05 * ((i % 3) - 1) - camX * depth, span) - 30;
                    g.setColor(new Color(255, 220, 100, (int) (16 + 36 * pulse)));          // soft glow
                    g.fill(new Rectangle2D.Double(x - 3, y - 3, 6, 6));
                    g.setColor(new Color(255, 250, 190, (int) (160 + 95 * pulse)));        // bright core
                    g.fill(new Rectangle2D.Double(x - 0.7, y - 0.7, 1.4, 1.4));
                    break;
                }
                case 4: {                                                  // pale wisps rising
                    y = vh * 0.35 + (i * 31) % (vh * 0.55) - ((t * 0.06 + i) % 16);
                    x = mod(i * 53 + t * (0.12 + (i % 3) * 0.05) - camX * depth, span) - 30;
                    g.setColor(new Color(170, 255, 200, (int) (24 + 40 * pulse)));
                    g.fill(new Ellipse2D.Double(x - 3, y - 3, 6, 6));
                    g.setColor(new Color(220, 255, 235, (int) (110 + 120 * pulse)));
                    g.fill(new Rectangle2D.Double(x - 0.4, y - 0.4, 1, 1));
                    g.setColor(new Color(170, 255, 200, (int) (40 * pulse)));
                    g.fill(new Rectangle2D.Double(x - 0.3, y + 1.2, 0.6, 2.4));
                    break;
                }
                case 7: {                                                  // glowing spores drifting and water drops falling
                    if (i % 4 == 0) {
                        x = mod(i * 61 - camX * depth, span) - 30;
                        y = mod(t * 1.7 + i * 29, vh + 20) - 10;
                        g.setColor(new Color(170, 225, 255, 150));
                        g.fill(new Rectangle2D.Double(x, y, 0.7, 2.4));
                    } else {
                        y = vh * 0.2 + (i * 43) % (vh * 0.7) + Math.sin(t * 0.02 + i * 2.3) * 9;
                        x = mod(i * 67 + Math.cos(t * 0.017 + i) * 14 - camX * depth, span) - 30;
                        Color sp = i % 3 == 0 ? new Color(110, 255, 220) : i % 3 == 1 ? new Color(170, 140, 255) : new Color(120, 200, 255);
                        g.setColor(new Color(sp.getRed(), sp.getGreen(), sp.getBlue(), (int) (22 + 34 * pulse)));
                        g.fill(new Ellipse2D.Double(x - 3, y - 3, 6, 6));
                        g.setColor(new Color(sp.getRed(), sp.getGreen(), sp.getBlue(), (int) (130 + 110 * pulse)));
                        g.fill(new Rectangle2D.Double(x - 0.4, y - 0.4, 1, 1));
                    }
                    break;
                }
                default: {                                                 // embers up, ash down
                    if (i % 3 == 0) {
                        y = mod(i * 23 + t * (0.22 + (i % 4) * 0.04), vh + 10) - 5;
                        x = mod(i * 71 + Math.sin(t * 0.03 + i) * 12 - camX * depth, span) - 30;
                        g.setColor(new Color(150, 140, 140, 150));
                        g.fill(new Rectangle2D.Double(x, y, 1.1, 0.8));
                    } else {
                        double sp = 0.35 + (i % 5) * 0.12;
                        y = vh + 8 - ((t * sp + i * 29) % (vh + 16));
                        x = mod(i * 47 + Math.sin(t * 0.03 + i) * 9 - camX * depth, span) - 30;
                        g.setColor(new Color(255, 120 + (i * 11) % 90, 40, (int) (120 + 110 * pulse)));
                        g.fill(new Rectangle2D.Double(x, y, 0.9, 0.9));
                        g.setColor(new Color(255, 90, 30, 38));
                        g.fill(new Ellipse2D.Double(x - 1.6, y - 1.6, 4, 4));
                    }
                }
            }
        }
    }

    /** Thin streaks of blood falling in the final area. */
    private static void bloodRain(Graphics2D g, double camX, int vw, int vh, long t) {
        for (int i = 0; i < 46; i++) {
            double x = mod(i * 37 - camX * (0.6 + (i % 3) * 0.2) - t * 0.35, vw + 30) - 15;
            double y = mod(i * 61 + t * (2.6 + (i % 4) * 0.5), vh + 24) - 12;
            g.setColor(new Color(190, 14, 20, 70 + (i % 4) * 22));
            g.fill(new Rectangle2D.Double(x, y, 0.6, 4 + (i % 3)));
        }
    }

    private static double mod(double v, double m) { return ((v % m) + m) % m; }
}

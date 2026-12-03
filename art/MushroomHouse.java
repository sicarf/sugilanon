package sugilanon.art;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * THE DWENDE'S MUSHROOM HOUSE, painted pixel by pixel (once) in two parts: the red spotted CAP and the cream BODY with its
 * arched door and round window. Only the cap shows while nobody is around; the body pushes it up out of the ground.
 */
public final class MushroomHouse {
    private static final int CAP_W = 76, CAP_H = 40, BODY_W = 60, BODY_H = 36;      // picture pixels
    private static final double UNIT = 0.5;                                          // game units per picture pixel
    private static final int LINE = rgb(52, 22, 24);
    private static BufferedImage cap, bodyShut, bodyOpen;

    /** How far (game units) the cap is lifted when the house is fully up. */
    public static final double LIFT = (BODY_H - 6) * UNIT;
    /** Where the door is, left or right of the middle of the house (game units). */
    public static final double DOOR_OFFSET = -3.5;

    private MushroomHouse() { }

    private static int rgb(int r, int g, int b) { return 0xFF000000 | (r << 16) | (g << 8) | b; }

    private interface Shape { boolean has(int x, int y); }

    private static boolean edge(Shape s, int x, int y) {
        return !s.has(x - 2, y) || !s.has(x + 2, y) || !s.has(x, y - 2) || !s.has(x, y + 2) || !s.has(x - 1, y - 1) || !s.has(x + 1, y - 1);
    }

    private static boolean disc(int x, int y, double cx, double cy, double rx, double ry) {
        double dx = (x + 0.5 - cx) / rx, dy = (y + 0.5 - cy) / ry;
        return dx * dx + dy * dy <= 1;
    }

    private static BufferedImage paintCap() {
        Shape s = (x, y) -> {
            if (x < 0 || y < 0 || x >= CAP_W || y >= CAP_H) return false;
            if (y <= 31) return disc(x, y, CAP_W / 2.0, 31.5, CAP_W / 2.0, 31.5);
            double k = (y - 31) / 9.0;                                                // the rounded lip under the dome
            return Math.abs(x + 0.5 - CAP_W / 2.0) <= CAP_W / 2.0 * (1 - 0.22 * k * k);
        };
        double[][] spots = { { 20, 14, 7, 6 }, { 47, 8, 8, 5.5 }, { 61, 24, 6.5, 6 }, { 35, 27, 5.5, 4.5 }, { 7, 29, 4, 4.5 } };
        BufferedImage img = new BufferedImage(CAP_W, CAP_H, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < CAP_H; y++) {
            for (int x = 0; x < CAP_W; x++) {
                if (!s.has(x, y)) continue;
                int c = rgb(166, 46, 42);
                if (disc(x, y, 30, 18, 24, 15)) c = rgb(186, 58, 46);                 // light from the upper left
                if (y > 32 - (x % 2)) c = rgb(128, 32, 36);                           // shaded rim
                for (double[] p : spots)
                    if (disc(x, y, p[0], p[1], p[2], p[3])) c = disc(x, y, p[0] - 1, p[1] - 1, p[2] * 0.6, p[3] * 0.6) ? rgb(236, 140, 66) : rgb(214, 108, 50);
                if (edge(s, x, y)) c = LINE;
                img.setRGB(x, y, c);
            }
        }
        return img;
    }

    private static BufferedImage paintBody(boolean open) {
        Shape s = (x, y) -> {
            if (x < 0 || y < 0 || x >= BODY_W || y >= BODY_H) return false;
            double half = 27 + 3 * Math.sin(Math.PI * Math.min(1, y / (double) BODY_H));
            if (y > BODY_H - 7) { double k = (y - (BODY_H - 7)) / 7.0; half -= 7 * k * k; }
            return Math.abs(x + 0.5 - BODY_W / 2.0) <= half;
        };
        Shape door = (x, y) -> x >= 15 && x < 31 && y < BODY_H - 1 && (y >= 21 || disc(x, y, 23, 21, 8, 9));
        BufferedImage img = new BufferedImage(BODY_W, BODY_H, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < BODY_H; y++) {
            for (int x = 0; x < BODY_W; x++) {
                if (!s.has(x, y)) continue;
                int c = x > 44 ? rgb(212, 196, 164) : rgb(236, 224, 194);
                if (y < 11 - (x % 2)) c = rgb(188, 168, 138);                         // shadow under the cap
                if (y > BODY_H - 6) c = rgb(204, 186, 152);
                if (disc(x, y, 43.5, 21, 7.5, 7.5)) {                                 // the round window
                    c = disc(x, y, 43.5, 21, 5.5, 5.5) ? (x == 43 || y == 21 ? rgb(244, 248, 250) : rgb(146, 214, 238)) : LINE;
                }
                if (door.has(x, y)) {
                    if (edge(door, x, y)) c = LINE;
                    else if (open) c = disc(x, y, 23, 30, 6, 9) ? rgb(120, 76, 36) : rgb(54, 32, 20);        // dark, warm inside
                    else {
                        c = (x - 15) % 5 == 0 ? rgb(124, 76, 34) : rgb(162, 106, 50);
                        if (x >= 26 && x <= 27 && y >= 25 && y <= 26) c = rgb(250, 210, 90);                  // knob
                    }
                }
                if (edge(s, x, y)) c = LINE;
                img.setRGB(x, y, c);
            }
        }
        return img;
    }

    private static void blit(Graphics2D g, BufferedImage img, double x, double y) {
        AffineTransform at = AffineTransform.getTranslateInstance(x, y);
        at.scale(UNIT, UNIT);
        g.drawImage(img, at, null);
    }

    /**
     * @param centerX middle of the house, @param base the ground line
     * @param rise 0 = only the cap lies on the ground, 1 = standing (a little over 1 while it bounces)
     */
    public static void draw(Graphics2D g, double centerX, double base, double rise, boolean doorOpen) {
        if (cap == null) { cap = paintCap(); bodyShut = paintBody(false); bodyOpen = paintBody(true); }
        Object oldHint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        double lift = LIFT * Math.max(0, rise);
        if (rise > 0) {
            Graphics2D b = (Graphics2D) g.create();
            b.clip(new java.awt.geom.Rectangle2D.Double(centerX - 40, base - 80, 80, 80));          // nothing shows below the ground
            blit(b, doorOpen ? bodyOpen : bodyShut, centerX - BODY_W * UNIT / 2, base - BODY_H * UNIT * rise);
            b.dispose();
        } else {
            g.setColor(new Color(0, 0, 0, 70));
            g.fill(new java.awt.geom.Ellipse2D.Double(centerX - 19, base - 1.5, 38, 3));
        }
        blit(g, cap, centerX - CAP_W * UNIT / 2, base - CAP_H * UNIT - lift);
        if (oldHint != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
    }
}

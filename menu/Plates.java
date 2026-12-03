package sugilanon.menu;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * The shared pieces of the game's bronze-and-glass look, in game units: a smoked-glass plate with a bronze lip and diamond studs, a title tab that
 * sits on the top edge of a plate, and a diamond. The opening comic, the ending and other screens draw their panels with these.
 */
public final class Plates {
    private Plates() { }

    private static void r(Graphics2D g, Color c, double x, double y, double w, double h) { g.setColor(c); g.fill(new Rectangle2D.Double(x, y, w, h)); }

    public static void diamond(Graphics2D g, double cx, double cy, double rad, Color c) {
        Path2D.Double d = new Path2D.Double(); d.moveTo(cx, cy - rad); d.lineTo(cx + rad, cy); d.lineTo(cx, cy + rad); d.lineTo(cx - rad, cy); d.closePath();
        g.setColor(c); g.fill(d);
    }

    /** A plate of smoked glass (alpha = how see-through) with a bronze lip, thin gold sides, an inner line and diamond studs. */
    public static void glass(Graphics2D g, double x, double y, double w, double h, int alpha) {
        r(g, new Color(0, 0, 0, 110), x + 0.7, y + 1.2, w, h);
        for (double k = 0; k < h; k += 0.5) r(g, new Color(14 + (int) (10 * k / h), 9, 13, alpha), x, y + k, w, 0.55);
        r(g, new Color(8, 5, 6), x - 0.7, y - 0.7, w + 1.4, 0.7); r(g, new Color(8, 5, 6), x - 0.7, y + h, w + 1.4, 0.7); r(g, new Color(8, 5, 6), x - 0.7, y, 0.7, h); r(g, new Color(8, 5, 6), x + w, y, 0.7, h);
        r(g, new Color(255, 232, 160), x, y, w, 0.6); r(g, new Color(150, 106, 52), x, y + h - 0.6, w, 0.6);
        r(g, new Color(176, 130, 66, 170), x, y, 0.5, h); r(g, new Color(176, 130, 66, 170), x + w - 0.5, y, 0.5, h);
        r(g, new Color(236, 186, 92, 70), x + 2.4, y + 2.4, w - 4.8, 0.35); r(g, new Color(236, 186, 92, 70), x + 2.4, y + h - 2.8, w - 4.8, 0.35);
        for (double[] c : new double[][] { { x, y }, { x + w, y }, { x, y + h }, { x + w, y + h } }) diamond(g, c[0], c[1], 1.9, new Color(255, 214, 120));
    }

    /** A bronze tab on the top edge of a plate with a diamond and a title in the pixel font. Returns its width. */
    public static double tab(Graphics2D g, double x, double plateY, String title) {
        double ps = 0.8, tw = MenuFont.width(title, ps, 1.6) + 24, ty = plateY - 7.5;
        r(g, new Color(0, 0, 0, 120), x + 0.6, ty + 1.0, tw, 10);
        r(g, new Color(8, 5, 6), x - 0.7, ty - 0.7, tw + 1.4, 10.7);
        for (double k = 0; k < 10; k += 0.5) r(g, new Color(64 - (int) (24 * k / 10), 42 - (int) (16 * k / 10), 28 - (int) (10 * k / 10)), x, ty + k, tw, 0.55);
        r(g, new Color(255, 232, 160), x, ty, tw, 0.6); r(g, new Color(176, 130, 66), x, ty + 9.3, tw, 0.7);
        diamond(g, x + 7, ty + 5, 2.6, new Color(236, 186, 92));
        MenuFont.draw(g, title, x + 14.4, ty + 2.3, ps, new Color(0, 0, 0, 200), 1.6);
        MenuFont.draw(g, title, x + 14, ty + 1.9, ps, new Color(255, 232, 160), 1.6);
        return tw;
    }

    /** A key on a small bronze cap followed by its label; returns the x after it. */
    public static double hint(Graphics2D g, String key, String label, double x, double y, boolean bright) {
        double kw = MenuFont.width(key, 0.55, 1.0) + 4.4;
        r(g, new Color(0, 0, 0, 160), x - 0.5, y - 0.5, kw + 1, 7.6);
        r(g, new Color(176, 130, 66), x, y, kw, 6.6); r(g, new Color(255, 232, 160), x, y, kw, 0.6); r(g, new Color(60, 42, 34), x + 0.6, y + 0.6, kw - 1.2, 4.4);
        MenuFont.draw(g, key, x + 2.2, y + 1.3, 0.55, new Color(255, 214, 120), 1.0);
        MenuFont.draw(g, label, x + kw + 2.4, y + 1.3, 0.55, bright ? new Color(238, 244, 214) : new Color(190, 204, 186), 1.2);
        return x + kw + 2.4 + MenuFont.width(label, 0.55, 1.2) + 7;
    }
}

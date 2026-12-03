package sugilanon.menu;

import sugilanon.world.World;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * THE TITLE OF AN AREA, shown when it starts: a dark band sweeps in across the picture, "AREA 3" is flanked by gold lines that grow from the
 * middle, the name is written letter by letter in big pixel letters, and a flourish with a diamond closes it before everything fades away.
 * One number drives it all: the age in frames since the area began.
 */
public final class AreaBanner {
    private static final int VIEW_W = World.VIEW_W;

    private AreaBanner() { }

    private static double ease(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    private static void rect(Graphics2D g, Color c, double x, double y, double w, double h) { g.setColor(c); g.fill(new Rectangle2D.Double(x, y, w, h)); }

    private static void diamond(Graphics2D g, double cx, double cy, double r, Color c) {
        Path2D.Double d = new Path2D.Double(); d.moveTo(cx, cy - r); d.lineTo(cx + r, cy); d.lineTo(cx, cy + r); d.lineTo(cx - r, cy); d.closePath();
        g.setColor(c); g.fill(d);
    }

    public static void draw(Graphics2D g, int area, String name, int age) {
        int total = World.BANNER_FRAMES, fadeStart = total - 40;
        double out = 1 - ease((age - fadeStart) / 40.0), band = ease(age / 22.0) * out, cx = VIEW_W / 2.0;
        if (band <= 0.01) return;
        String top = area == 0 ? "TUTORIAL" : "AREA " + area, title = name.toUpperCase();
        double y0 = 58, h = 46;
        // the dark band: strong in the middle, fading to nothing at the left and right edges
        for (int x = 0; x < VIEW_W; x += 2) {
            double edge = Math.sin(Math.PI * x / VIEW_W), a = Math.pow(edge, 0.6) * 150 * band;
            rect(g, new Color(4, 6, 12, (int) a), x, y0, 2.05, h);
        }
        // "AREA 3" between two growing gold lines
        double tw = MenuFont.width(top, 0.8, 2.6), line = 60 * ease((age - 8) / 24.0) * out, ty = y0 + 6;
        Color gold = new Color(236, 186, 92), goldHi = new Color(255, 226, 150);
        double ta = ease((age - 6) / 16.0) * out;
        MenuFont.draw(g, top, cx - tw / 2 + 0.6, ty + 0.6, 0.8, new Color(0, 0, 0, (int) (200 * ta)), 2.6);
        MenuFont.draw(g, top, cx - tw / 2, ty, 0.8, new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), (int) (255 * ta)), 2.6);
        rect(g, new Color(176, 130, 66, (int) (200 * out)), cx - tw / 2 - 8 - line, ty + 2.6, line, 0.6);
        rect(g, new Color(176, 130, 66, (int) (200 * out)), cx + tw / 2 + 8, ty + 2.6, line, 0.6);
        diamond(g, cx - tw / 2 - 5, ty + 2.9, 1.9, new Color(goldHi.getRed(), goldHi.getGreen(), goldHi.getBlue(), (int) (255 * ta)));
        diamond(g, cx + tw / 2 + 5, ty + 2.9, 1.9, new Color(goldHi.getRed(), goldHi.getGreen(), goldHi.getBlue(), (int) (255 * ta)));
        // the name, letter by letter
        int shown = (int) Math.max(0, Math.min(title.length(), (age - 14) * 0.9));
        double nps = title.length() > 16 ? 1.25 : 1.6, nw = MenuFont.width(title, nps, 2.2), ny = ty + 11;
        String part = title.substring(0, shown);
        double na = out;
        MenuFont.draw(g, part, cx - nw / 2 + 0.9, ny + 0.9, nps, new Color(0, 0, 0, (int) (210 * na)), 2.2);
        MenuFont.draw(g, part, cx - nw / 2, ny, nps, new Color(244, 240, 226, (int) (255 * na)), 2.2);
        if (shown < title.length() && age % 6 < 3) rect(g, new Color(255, 214, 120, (int) (230 * na)), cx - nw / 2 + MenuFont.width(part, nps, 2.2) + 1.2, ny, 1.2, MenuFont.GLYPH_H * nps);
        // the flourish
        double fl = 70 * ease((age - 30) / 26.0) * out, fy = ny + MenuFont.GLYPH_H * nps + 4.5;
        rect(g, new Color(176, 130, 66, (int) (210 * out)), cx - fl, fy, fl * 2, 0.6);
        UiKit.batek(g, cx - fl * 0.55, fy + 1.1, fl * 1.1, 1.6, new Color(170, 24, 36, (int) (190 * out)));
        diamond(g, cx, fy + 0.3, 2.3, new Color(40, 24, 10, (int) (255 * out)));
        diamond(g, cx, fy + 0.3, 1.6, new Color(goldHi.getRed(), goldHi.getGreen(), goldHi.getBlue(), (int) (255 * out)));
    }
}

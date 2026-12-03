package sugilanon.menu;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** How buttons and panels of the menus look: dark glass on a brown wooden shelf, like the reference game. */
public final class MenuStyle {
    public static final Color TEXT = new Color(238, 234, 250);
    public static final Color TEXT_SHADOW = new Color(8, 4, 18);
    public static final Color GOLD = new Color(255, 214, 120);
    public static final Color BLOOD = new Color(214, 36, 56);
    public static final double TEXT_SIZE = 1.25, TEXT_SPACING = 2;

    private MenuStyle() { }

    private static int hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h ^= h >>> 13; h *= 0x5bd1e995;
        return (h ^ (h >>> 15)) & 0x7fffffff;
    }

    private static void rect(Graphics2D g, double x, double y, double w, double h) { g.fill(new Rectangle2D.Double(x, y, w, h)); }

    /** A menu button. The selected one glows gold, shows arrows and breathes slowly. */
    public static void button(Graphics2D g, double x, double y, double w, double h, String label, boolean selected, long tick) {
        button(g, x, y, w, h, label, selected, tick, TEXT_SIZE, TEXT_SPACING, true);
    }

    private static final java.util.Map<String, double[]> EASE = new java.util.HashMap<>();      // how "chosen" each button is right now (0..1), eased every frame
    private static final String[] ARROW = { "...#....", "..##....", ".#######", "########", ".#######", "..##....", "...#...." };

    private static Color mixC(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t), (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t), (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }

    private static void diamond(Graphics2D g, double cx, double cy, double r, Color c) {
        java.awt.geom.Path2D.Double p = new java.awt.geom.Path2D.Double();
        p.moveTo(cx, cy - r); p.lineTo(cx + r, cy); p.lineTo(cx, cy + r); p.lineTo(cx - r, cy); p.closePath();
        g.setColor(c); g.fill(p);
    }

    /**
     * A premium menu choice: a smoked-glass plate framed in bronze (bright lip on top, shade below) with a thin inner gold line, diamond studs
     * and little batek notches. The chosen one warms up: its glass turns amber, a band of light sweeps across, a gold glow gathers under it,
     * the letters turn gold with a soft shadow and a gold arrow slides in and bobs. Every number eases each frame, so nothing ever jumps.
     * Disabled choices are dim and never get the arrow.
     */
    /** Draws only the plate of a choice (glass, bronze frame, studs, shelf, glow) and returns how "chosen" it is (0..1, eased). */
    public static double plate(Graphics2D g, double x, double y, double w, double h, String label, boolean selected, long tick, boolean enabled) {
        String key = Math.round(x * 4) + "," + Math.round(y * 4) + "," + label;
        double[] st = EASE.computeIfAbsent(key, k -> new double[1]);
        st[0] += ((selected && enabled ? 1.0 : 0.0) - st[0]) * 0.22;
        double e = st[0], body = h - 2.0, d = UiKit.dread();
        Color gold = new Color(236, 186, 92), goldHi = new Color(255, 232, 160), bronzeLo = new Color(98, 66, 32);
        // soft shadow under the plate
        g.setColor(new Color(0, 0, 0, 70)); rect(g, x + 0.6, y + 1.2, w, body);
        // the glass: a vertical gradient, brown wood at first, smoky dark later, amber when chosen
        Color top = mixC(new Color(112, 78, 52, 210), new Color(22, 18, 28, 196), d), bot = mixC(new Color(80, 54, 36, 224), new Color(10, 8, 14, 214), d);
        Color hotTop = new Color(96, 52, 24, 226), hotBot = new Color(48, 22, 12, 232);
        for (double k = 0; k < body; k += 0.5) {
            double t = k / body;
            g.setColor(mixC(mixC(top, bot, t), mixC(hotTop, hotBot, t), e));
            rect(g, x, y + k, w, 0.55);
        }
        // light sweeping across the chosen plate
        if (e > 0.05) {
            double sweep = ((tick * 0.9) % (w * 2.4)) - w * 0.7, bw = w * 0.22;
            java.awt.Shape clip = g.getClip();
            g.clip(new Rectangle2D.Double(x, y, w, body));
            java.awt.geom.Path2D.Double band = new java.awt.geom.Path2D.Double();
            band.moveTo(x + sweep, y + body); band.lineTo(x + sweep + bw, y); band.lineTo(x + sweep + bw * 2, y); band.lineTo(x + sweep + bw, y + body); band.closePath();
            g.setColor(new Color(255, 214, 140, (int) (34 * e))); g.fill(band);
            g.setClip(clip);
        }
        rect(g, x, y, w, 0.7); g.setColor(new Color(255, 236, 190, (int) (26 + 40 * e))); rect(g, x, y, w, 0.7);        // glassy highlight along the top
        // the bronze frame: a bright lip on top, shade below, thin sides
        g.setColor(new Color(10, 6, 6, 230)); rect(g, x - 0.7, y - 0.7, w + 1.4, 0.7); rect(g, x - 0.7, y + body, w + 1.4, 0.7); rect(g, x - 0.7, y, 0.7, body); rect(g, x + w, y, 0.7, body);
        g.setColor(mixC(new Color(176, 130, 66, 190), goldHi, e)); rect(g, x, y, w, 0.55);
        g.setColor(mixC(new Color(120, 82, 40, 190), gold, e * 0.8)); rect(g, x, y + body - 0.55, w, 0.55);
        g.setColor(mixC(new Color(120, 82, 40, 130), gold, e * 0.7)); rect(g, x, y, 0.5, body); rect(g, x + w - 0.5, y, 0.5, body);
        g.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), (int) (44 + 70 * e)));                         // a thin inner gold line
        rect(g, x + 1.5, y + 1.5, w - 3, 0.3); rect(g, x + 1.5, y + body - 1.8, w - 3, 0.3);
        // diamond studs on the corners and little batek notches on the bottom edge
        for (double[] c : new double[][] { { x, y }, { x + w, y } }) diamond(g, c[0], c[1], 1.4, mixC(bronzeLo, goldHi, 0.55 + 0.45 * e));
        g.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), (int) (50 + 80 * e)));
        for (int i = 0; i < 4; i++) { double nx = x + 5 + i * 2.4; java.awt.geom.Path2D.Double tri = new java.awt.geom.Path2D.Double(); tri.moveTo(nx, y + body - 0.6); tri.lineTo(nx + 1.0, y + body - 2.0); tri.lineTo(nx + 2.0, y + body - 0.6); tri.closePath(); g.fill(tri);
            double mx = x + w - 5 - i * 2.4 - 2; java.awt.geom.Path2D.Double tr2 = new java.awt.geom.Path2D.Double(); tr2.moveTo(mx, y + body - 0.6); tr2.lineTo(mx + 1.0, y + body - 2.0); tr2.lineTo(mx + 2.0, y + body - 0.6); tr2.closePath(); g.fill(tr2); }
        // the wooden shelf under it, with two little feet
        g.setColor(new Color((int) (150 + (64 - 150) * d), (int) (104 + (34 - 104) * d), (int) (62 + (30 - 62) * d)));
        rect(g, x - 1, y + body + 0.7, w + 2, 1.0);
        g.setColor(new Color((int) (104 + (40 - 104) * d), (int) (68 + (22 - 68) * d), (int) (40 + (22 - 40) * d)));
        rect(g, x - 1, y + body + 1.7, 2.2, 1.0); rect(g, x + w - 1.2, y + body + 1.7, 2.2, 1.0);
        if (e > 0.04) {                                                                                                     // a warm glow gathering under the chosen plate
            for (int i = 0; i < 4; i++) { g.setColor(new Color(255, 170, 70, (int) (e * (30 - i * 7)))); rect(g, x - 1 - i, y + body + 0.5, w + 2 + i * 2, 1.0 + i * 0.8); }
        }
        return e;
    }

    public static void button(Graphics2D g, double x, double y, double w, double h, String label, boolean selected, long tick, double size, double spacing, boolean enabled) {
        double e = plate(g, x, y, w, h, label, selected, tick, enabled), body = h - 2.0;
        Color gold = new Color(236, 186, 92);
        // the letters
        Color base = new Color(238, 236, 252);
        Color tc = !enabled ? new Color(98, 90, 112) : mixC(base, new Color(255, 214, 120), e);
        double ty = y + (body - MenuFont.GLYPH_H * size) / 2 + 0.2, sp = spacing + 0.35 * e;
        if (e > 0.1) MenuFont.drawCentered(g, label, x + w / 2 + 0.3, ty + 0.9, size, new Color(120, 52, 8, (int) (130 * e)), new Color(0, 0, 0, 0), sp);        // a warm shadow under gold letters
        MenuFont.drawCentered(g, label, x + w / 2, ty, size, tc, TEXT_SHADOW, sp);
        // the arrow: gold, sliding in from the right, bobbing, and shrinking away (turning grey) when the choice is left
        if (e > 0.04) {
            double cell = 0.8 * (0.35 + 0.65 * e);
            double ax = x + w + 3.5 + (1 - e) * -5 + Math.sin(tick * 0.2) * 1.1 * e, ay = y + (body - 7 * cell) / 2;
            Color ac = e > 0.55 ? gold : new Color(150, 140, 130);
            g.setColor(new Color(255, 190, 80, (int) (60 * e))); g.fill(new java.awt.geom.Ellipse2D.Double(ax - 1.5, ay - 1.0, 8 * cell + 3, 7 * cell + 2));
            g.setColor(ac);
            for (int r = 0; r < ARROW.length; r++)
                for (int c = 0; c < 8; c++)
                    if (ARROW[r].charAt(c) == '#') rect(g, ax + c * cell, ay + r * cell, cell + 0.05, cell + 0.05);
        }
    }

    /** A dark framed panel: carved wood with a woven banig border, bronze suns in the corners and blood dripping from the top. */
    public static void panel(Graphics2D g, double x, double y, double w, double h) {
        UiKit.frame(g, x, y, w, h, h >= 40 && w >= 80);
    }

    /** A heading with a tribal zigzag in blood red under it. */
    public static void heading(Graphics2D g, String text, double x, double y, double ps) {
        MenuFont.drawShadow(g, text, x, y, ps, new Color(238, 228, 204), TEXT_SHADOW, 1.5);
        double w = MenuFont.width(text, ps, 1.5);
        UiKit.batek(g, x, y + MenuFont.GLYPH_H * ps + 2.5, w * 0.7, 2.2, BLOOD);
        UiKit.weave(g, x, y + MenuFont.GLYPH_H * ps + 5.2, w * 0.7, 1.4);
    }
}

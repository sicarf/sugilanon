package sugilanon.menu;

import sugilanon.world.World;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * THE GIFT CARD: when a dwende hands over a gift (holy water, bawang, an agimat ...) a bronze-and-glass card slides down, a ring of golden rays turns
 * behind a little picture of the gift, its name appears in big letters and what it does is written under it. The game keeps running while it shows.
 * (The Espada ni Panday has its own great cinematic, SwordReveal.)
 */
public final class GiftCard {
    public static final int FRAMES = 330;
    private static final int VIEW_W = World.VIEW_W;

    private GiftCard() { }

    private static double ease(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    private static void rect(Graphics2D g, Color c, double x, double y, double w, double h) { g.setColor(c); g.fill(new Rectangle2D.Double(x, y, w, h)); }
    private static void diamond(Graphics2D g, double cx, double cy, double r, Color c) {
        Path2D.Double d = new Path2D.Double(); d.moveTo(cx, cy - r); d.lineTo(cx + r, cy); d.lineTo(cx, cy + r); d.lineTo(cx - r, cy); d.closePath();
        g.setColor(c); g.fill(d);
    }

    private static List<String> wrap(String text, double ps, double maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String w : text.replace("[", "").replace("]", "").toUpperCase().split(" ")) {                       // the pixel font has no brackets
            String test = cur.length() == 0 ? w : cur + " " + w;
            if (cur.length() > 0 && MenuFont.width(test, ps, 1.2) > maxW) { out.add(cur.toString()); cur = new StringBuilder(w); } else cur = new StringBuilder(test);
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    /** age = frames since the gift was given. */
    public static void draw(Graphics2D g, String name, String desc, int age, long tick) {
        double in = ease(age / 22.0), out = 1 - ease((age - (FRAMES - 30)) / 30.0), a = in * out;
        if (a <= 0.01) return;
        String title = name.toUpperCase();
        double nps = MenuFont.width(title, 1.0, 1.8) > 150 ? 0.8 : 1.0;
        List<String> lines = wrap(desc, 0.56, 150);
        double w = 218, h = 40 + lines.size() * 7.4, x = (VIEW_W - w) / 2.0, y = 30 + (1 - in) * -50;
        java.awt.Composite keep = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) Math.min(1, a * 1.2)));
        // the glass plate and its frame
        rect(g, new Color(0, 0, 0, 110), x + 0.8, y + 1.4, w, h);
        for (double k = 0; k < h; k += 0.5) rect(g, new Color(16 + (int) (12 * k / h), 10, 14, 228), x, y + k, w, 0.55);
        g.setPaint(new java.awt.RadialGradientPaint((float) (x + 34), (float) (y + h / 2), 56f, new float[] { 0f, 1f }, new Color[] { new Color(255, 190, 90, 70), new Color(255, 190, 90, 0) }));
        g.fill(new Rectangle2D.Double(x, y, w * 0.5, h)); g.setPaint(null);
        rect(g, new Color(8, 5, 6), x - 0.8, y - 0.8, w + 1.6, 0.8); rect(g, new Color(8, 5, 6), x - 0.8, y + h, w + 1.6, 0.8); rect(g, new Color(8, 5, 6), x - 0.8, y, 0.8, h); rect(g, new Color(8, 5, 6), x + w, y, 0.8, h);
        rect(g, new Color(255, 232, 160), x, y, w, 0.7); rect(g, new Color(150, 106, 52), x, y + h - 0.7, w, 0.7);
        rect(g, new Color(176, 130, 66, 170), x, y, 0.6, h); rect(g, new Color(176, 130, 66, 170), x + w - 0.6, y, 0.6, h);
        rect(g, new Color(236, 186, 92, 80), x + 3, y + 3, w - 6, 0.4); rect(g, new Color(236, 186, 92, 80), x + 3, y + h - 3.4, w - 6, 0.4);
        for (double[] c : new double[][] { { x, y }, { x + w, y }, { x, y + h }, { x + w, y + h } }) diamond(g, c[0], c[1], 2.0, new Color(255, 214, 120));
        // the heading
        MenuFont.drawCentered(g, "NATANGGAP ANG REGALO", x + w / 2 + 16, y + 5.5, 0.58, new Color(236, 186, 92), new Color(0, 0, 0, 200), 2.4);
        // the gift picture on turning rays
        double cx = x + 32, cy = y + h / 2 + 3, rot = tick * 0.02;
        for (int i = 0; i < 12; i++) {
            double an = rot + i * Math.PI / 6, r1 = 8, r2 = i % 2 == 0 ? 22 : 15;
            Path2D.Double ray = new Path2D.Double(); ray.moveTo(cx + Math.cos(an - 0.09) * r1, cy + Math.sin(an - 0.09) * r1); ray.lineTo(cx + Math.cos(an) * r2, cy + Math.sin(an) * r2); ray.lineTo(cx + Math.cos(an + 0.09) * r1, cy + Math.sin(an + 0.09) * r1); ray.closePath();
            g.setColor(new Color(255, 214, 120, i % 2 == 0 ? 150 : 90)); g.fill(ray);
        }
        g.setColor(new Color(8, 5, 6)); g.fill(new Ellipse2D.Double(cx - 9, cy - 9, 18, 18));
        g.setColor(new Color(176, 130, 66)); g.fill(new Ellipse2D.Double(cx - 8.2, cy - 8.2, 16.4, 16.4));
        g.setColor(new Color(30, 20, 28)); g.fill(new Ellipse2D.Double(cx - 7.2, cy - 7.2, 14.4, 14.4));
        icon(g, name, cx, cy);
        // the name and what it does
        double tx = x + 62;
        MenuFont.draw(g, title, tx + 0.7, y + 15.7, nps, new Color(0, 0, 0, 210), 1.8);
        MenuFont.draw(g, title, tx, y + 15, nps, new Color(255, 232, 160), 1.8);
        rect(g, new Color(176, 130, 66, 150), tx, y + 15 + MenuFont.GLYPH_H * nps + 2, w - 72, 0.5);
        double ly = y + 15 + MenuFont.GLYPH_H * nps + 5;
        for (String ln : lines) { MenuFont.draw(g, ln, tx, ly, 0.56, new Color(226, 220, 236), 1.2); ly += 7.4; }
        for (int i = 0; i < 10; i++) {                                                                                  // sparkles
            double sx = x + 8 + ((i * 41 + 7) % (int) (w - 16)), sy = y + h - 3 - ((tick * (0.25 + (i % 3) * 0.08) + i * 17) % (h - 6)), tw = 0.5 + 0.5 * Math.sin(tick * 0.14 + i * 2.1);
            rect(g, new Color(255, 220, 140, (int) (200 * tw)), sx, sy, 1, 1);
        }
        g.setComposite(keep);
    }

    /** A little picture for the gift: a water drop, a garlic bulb, a charm gem, or both supplies for the endless gift. */
    private static void icon(Graphics2D g, String name, double cx, double cy) {
        String n = name.toUpperCase();
        if (n.contains("HOLY")) drop(g, cx, cy, new Color(110, 190, 255));
        else if (n.contains("BAWANG") || n.contains("GARLIC")) bulb(g, cx, cy);
        else if (n.contains("SUPLAY")) { drop(g, cx - 3.2, cy + 0.6, new Color(110, 190, 255)); bulb(g, cx + 3.4, cy + 0.6); }
        else { diamond(g, cx, cy, 5.2, new Color(60, 30, 100)); diamond(g, cx, cy, 4.2, new Color(190, 120, 255)); diamond(g, cx - 0.6, cy - 0.8, 1.6, new Color(255, 240, 255)); }
    }

    private static void drop(Graphics2D g, double cx, double cy, Color c) {
        Path2D.Double d = new Path2D.Double(); d.moveTo(cx, cy - 5.4); d.curveTo(cx + 1, cy - 2.4, cx + 4.2, cy - 0.4, cx + 4.2, cy + 1.8); d.curveTo(cx + 4.2, cy + 4.6, cx - 4.2, cy + 4.6, cx - 4.2, cy + 1.8); d.curveTo(cx - 4.2, cy - 0.4, cx - 1, cy - 2.4, cx, cy - 5.4); d.closePath();
        g.setColor(new Color(20, 40, 90)); g.setStroke(new java.awt.BasicStroke(1.4f)); g.draw(d); g.setStroke(new java.awt.BasicStroke(1f));
        g.setColor(c); g.fill(d); g.setColor(new Color(235, 248, 255)); g.fill(new Ellipse2D.Double(cx - 2.6, cy - 0.2, 1.4, 2.2));
    }

    private static void bulb(Graphics2D g, double cx, double cy) {
        Path2D.Double d = new Path2D.Double(); d.moveTo(cx, cy - 5.4); d.curveTo(cx + 1.2, cy - 3.2, cx + 4.4, cy - 1.8, cx + 4.4, cy + 1.2); d.curveTo(cx + 4.4, cy + 4.4, cx - 4.4, cy + 4.4, cx - 4.4, cy + 1.2); d.curveTo(cx - 4.4, cy - 1.8, cx - 1.2, cy - 3.2, cx, cy - 5.4); d.closePath();
        g.setColor(new Color(70, 60, 40)); g.setStroke(new java.awt.BasicStroke(1.4f)); g.draw(d); g.setStroke(new java.awt.BasicStroke(1f));
        g.setColor(new Color(244, 238, 214)); g.fill(d);
        g.setColor(new Color(190, 176, 140)); g.fill(new Rectangle2D.Double(cx - 0.3, cy - 3, 0.6, 7)); g.fill(new Rectangle2D.Double(cx - 2.4, cy - 1, 0.5, 5)); g.fill(new Rectangle2D.Double(cx + 1.9, cy - 1, 0.5, 5));
        g.setColor(new Color(150, 170, 110)); g.fill(new Rectangle2D.Double(cx - 0.4, cy - 7, 0.8, 2));
    }
}

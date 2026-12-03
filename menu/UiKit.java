package sugilanon.menu;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * THE LOOK OF THE GAME'S INTERFACE: dark carved wood, woven banig borders, tribal batek zigzags, a bronze sun in the corners and thin
 * blood dripping from the edges. Dark, a little frightening, and taken from Philippine crafts (the banig mat, the batek tattoo of the
 * Kalinga, the sun of the flag, bronze of the old anting-anting). All the panels, buttons, slots and boxes of the game use these
 * few pieces, so the whole UI always agrees. Frames and planks are painted once into small pictures and then only copied.
 */
public final class UiKit {
    public static final Color INK = new Color(10, 6, 8), WOOD = new Color(32, 19, 16), WOOD_LIGHT = new Color(78, 46, 32),
            BRONZE = new Color(168, 120, 58), BRONZE_LIGHT = new Color(230, 186, 104), BLOOD = new Color(172, 24, 36), BLOOD_DARK = new Color(86, 12, 20),
            EMBER = new Color(255, 118, 48), BONE = new Color(234, 224, 198);
    private static final int S = 4;                                               // picture pixels per game unit in the cached pictures
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    private UiKit() { }

    // ------------------------------------------------------------------ how scary the interface is (0 = bright and friendly ... 1 = dark and bloody)
    private static final int STAGES = 5;
    private static int stage = STAGES - 1;                                        // menus are always fully dark

    /** Sets the dread (0..1). The game raises it level by level; the pictures are cached for each of 5 steps. */
    public static void setDread(double d) { stage = (int) Math.round(Math.max(0, Math.min(1, d)) * (STAGES - 1)); }
    public static double dread() { return stage / (double) (STAGES - 1); }
    private static String tag() { return "~" + stage; }

    private static Color blend(Color a, Color b, double t) {
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t), (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }
    /** A dark colour made lighter and warmer while the dread is low. */
    private static Color lit(Color c) { return blend(c, new Color(142, 108, 70, c.getAlpha()), 0.55 * (1 - dread())); }
    /** Blood red turns into sunny gold while the dread is low. */
    private static Color warm(Color c) { return blend(c, new Color(228, 178, 72, c.getAlpha()), 0.9 * (1 - dread())); }

    private static int hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h ^= h >>> 13; h *= 0x5bd1e995;
        return (h ^ (h >>> 15)) & 0x7fffffff;
    }

    private static void r(Graphics2D g, Color c, double x, double y, double w, double h) { g.setColor(c); g.fill(new Rectangle2D.Double(x, y, w, h)); }

    // ------------------------------------------------------------------ small ornaments
    /** A strip of woven banig: diamonds of bone and blood on dark red, the pattern of a Filipino sleeping mat. */
    public static void weave(Graphics2D g, double x, double y, double w, double h) {
        final double c = 1.0;
        int cols = (int) Math.ceil(w / c), rows = (int) Math.ceil(h / c);
        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < cols; i++) {
                int dx = Math.abs(i % 8 - 4), dy = Math.abs(j % 4 - 2);
                int d = dx + dy;
                Color col = d <= 1 ? warm(BLOOD) : d == 2 ? new Color(206, 190, 150) : (i + j) % 2 == 0 ? warm(BLOOD_DARK) : warm(new Color(52, 10, 16));
                r(g, col, x + i * c, y + j * c, Math.min(c, w - i * c), Math.min(c, h - j * c));
            }
        }
        r(g, new Color(0, 0, 0, 90), x, y + h - 0.5, w, 0.5);
    }

    /** The same weave running downwards (for the sides of a frame). */
    public static void weaveDown(Graphics2D g, double x, double y, double w, double h) {
        final double c = 1.0;
        int cols = (int) Math.ceil(w / c), rows = (int) Math.ceil(h / c);
        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < cols; i++) {
                int dx = Math.abs(j % 8 - 4), dy = Math.abs(i % 4 - 2);
                int d = dx + dy;
                Color col = d <= 1 ? warm(BLOOD) : d == 2 ? new Color(206, 190, 150) : (i + j) % 2 == 0 ? warm(BLOOD_DARK) : warm(new Color(52, 10, 16));
                r(g, col, x + i * c, y + j * c, Math.min(c, w - i * c), Math.min(c, h - j * c));
            }
        }
    }

    /** A row of tribal triangles (the zigzag of the batek tattoos). */
    public static void batek(Graphics2D g, double x, double y, double w, double h, Color col) {
        Path2D p = new Path2D.Double();
        double step = h * 1.6;
        int n = (int) (w / step);
        for (int i = 0; i < n; i++) {
            double x0 = x + i * step;
            p.moveTo(x0, y + h); p.lineTo(x0 + step / 2, y); p.lineTo(x0 + step, y + h); p.closePath();
        }
        g.setColor(col);
        g.fill(p);
    }

    /** The eight-rayed sun (as on the flag), a bronze ornament. */
    public static void sun(Graphics2D g, double cx, double cy, double rad, Color col) {
        Path2D p = new Path2D.Double();
        for (int i = 0; i < 16; i++) {
            double ang = i * Math.PI / 8, rr = i % 2 == 0 ? rad : rad * 0.5;
            double px = cx + Math.cos(ang) * rr, py = cy + Math.sin(ang) * rr;
            if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
        }
        p.closePath();
        g.setColor(INK);
        g.fill(new Ellipse2D.Double(cx - rad * 0.8, cy - rad * 0.8, rad * 1.6, rad * 1.6));
        g.setColor(col);
        g.fill(p);
        g.setColor(INK);
        g.fill(new Ellipse2D.Double(cx - rad * 0.26, cy - rad * 0.26, rad * 0.52, rad * 0.52));
    }

    /** Blood hanging from an edge: thin drips of different lengths. */
    public static void drips(Graphics2D g, double x, double y, double w, int seed, double maxLen) {
        int n = Math.max(2, (int) (w / 14));
        for (int i = 0; i < n; i++) {
            double dx = x + 5 + ((hash(i, seed) % 1000) / 1000.0) * (w - 10), len = 2.5 + ((hash(seed, i + 9) % 1000) / 1000.0) * maxLen;
            r(g, BLOOD, dx, y, 0.9, len);
            r(g, new Color(224, 60, 70), dx, y, 0.35, len * 0.8);
            g.setColor(BLOOD);
            g.fill(new Ellipse2D.Double(dx - 0.35, y + len - 0.4, 1.6, 1.6));
        }
    }

    /** A little skull made of squares. */
    public static void skull(Graphics2D g, double cx, double cy, double u, Color bone) {
        r(g, bone, cx - 3 * u, cy - 3 * u, 6 * u, 4.4 * u);
        r(g, bone, cx - 2 * u, cy + 1 * u, 4 * u, 2 * u);
        r(g, INK, cx - 2 * u, cy - 1.6 * u, 1.6 * u, 1.6 * u);
        r(g, INK, cx + 0.4 * u, cy - 1.6 * u, 1.6 * u, 1.6 * u);
        r(g, INK, cx - 0.4 * u, cy + 0.4 * u, 0.8 * u, 1.0 * u);
        for (int i = 0; i < 3; i++) r(g, INK, cx - 1.4 * u + i * 1.2 * u, cy + 2 * u, 0.4 * u, 1.0 * u);
    }

    /** A little blade pointing left or right: the selection mark of a button (instead of an arrow). */
    public static void blade(Graphics2D g, double x, double y, double w, double h, boolean right, Color col) {
        Path2D p = new Path2D.Double();
        if (right) { p.moveTo(x, y); p.lineTo(x + w, y + h / 2); p.lineTo(x, y + h); p.lineTo(x + w * 0.3, y + h / 2); }
        else { p.moveTo(x + w, y); p.lineTo(x, y + h / 2); p.lineTo(x + w, y + h); p.lineTo(x + w * 0.7, y + h / 2); }
        p.closePath();
        g.setColor(col);
        g.fill(p);
    }

    // ------------------------------------------------------------------ cached frames
    private static BufferedImage paint(String key, double w, double h, java.util.function.Consumer<Graphics2D> painter) {
        BufferedImage img = CACHE.get(key);
        if (img == null) {
            if (CACHE.size() > 90) CACHE.clear();
            img = new BufferedImage(Math.max(1, (int) Math.ceil(w * S)), Math.max(1, (int) Math.ceil(h * S)), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.scale(S, S);
            painter.accept(g);
            g.dispose();
            CACHE.put(key, img);
        }
        return img;
    }

    private static void draw(Graphics2D g, BufferedImage img, double x, double y, double w, double h) {
        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        java.awt.geom.AffineTransform at = new java.awt.geom.AffineTransform();
        at.translate(x, y);
        at.scale(1.0 / S, 1.0 / S);
        g.drawImage(img, at, null);
        if (old != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
    }

    /**
     * A panel: dark carved wood, a woven banig border, bronze corner suns, a batek zigzag along the top and (if bloody) drips.
     * Small panels (toasts, tips) get a thinner border so there is room for the words inside.
     */
    public static void frame(Graphics2D g, double x, double y, double w, double h, boolean bloody) {
        boolean small = h < 26 || w < 40;
        String key = tag() + "F" + Math.round(w * 2) + "x" + Math.round(h * 2) + (bloody && dread() > 0.55 ? "b" : "") + (small ? "s" : "");
        BufferedImage img = paint(key, w + 4, h + 4 + (bloody ? 9 : 0), p -> {
            p.translate(2, 2);
            double bw = small ? 1.6 : 2.6;
            r(p, new Color(0, 0, 0, 120), 1.5, 1.5, w, h);                               // shadow
            r(p, lit(new Color(24, 14, 12, 238)), 0, 0, w, h);                                // wood
            for (int i = 0; i < (int) (h / 3); i++) if (hash(i, (int) w) % 3 == 0) r(p, new Color(60, 34, 24, 90), 0, i * 3 + 1, w, 0.5);   // grain
            r(p, lit(INK), -0.8, -0.8, w + 1.6, h + 1.6);
            r(p, BRONZE, -0.2, -0.2, w + 0.4, h + 0.4);
            r(p, lit(new Color(24, 14, 12)), 0.4, 0.4, w - 0.8, h - 0.8);
            weave(p, 0.4, 0.4, w - 0.8, bw);                                              // the four woven sides
            weave(p, 0.4, h - 0.4 - bw, w - 0.8, bw);
            weaveDown(p, 0.4, 0.4 + bw, bw, h - 0.8 - 2 * bw);
            weaveDown(p, w - 0.4 - bw, 0.4 + bw, bw, h - 0.8 - 2 * bw);
            r(p, BRONZE_LIGHT, 0.4 + bw, 0.4 + bw, w - 0.8 - 2 * bw, 0.4);               // a thin bronze line inside the weave
            r(p, new Color(0, 0, 0, 110), 0.4 + bw, 0.8 + bw, w - 0.8 - 2 * bw, 2);        // the dark inner shadow
            if (!small) {
                batek(p, w / 2 - 14, bw + 1.1, 28, 1.7, warm(new Color(170, 24, 36, 200)));
                for (double[] c : new double[][] { { 0, 0 }, { w, 0 }, { 0, h }, { w, h } }) sun(p, c[0], c[1], 3.6, BRONZE_LIGHT);
            } else {
                for (double[] c : new double[][] { { 0, 0 }, { w, 0 }, { 0, h }, { w, h } }) r(p, BRONZE_LIGHT, c[0] - 1, c[1] - 1, 2, 2);
            }
            if (bloody && dread() > 0.55) drips(p, 0.4, bw + 0.4, w - 0.8, (int) w, small ? 4 : 8);
        });
        draw(g, img, x - 2, y - 2, w + 4, h + 4);
    }

    /** The wooden plank of a button. The selected one is stained with blood and breathes an ember glow. */
    public static void plank(Graphics2D g, double x, double y, double w, double h, boolean selected, boolean enabled, long tick) {
        String key = tag() + "P" + Math.round(w * 2) + "x" + Math.round(h * 2) + (selected ? "s" : "") + (enabled ? "" : "d");
        BufferedImage img = paint(key, w + 4, h + 4, p -> {
            p.translate(2, 2);
            Color base = !enabled ? new Color(24, 20, 20) : selected ? warm(new Color(62, 14, 20)) : lit(WOOD);
            r(p, new Color(0, 0, 0, 130), 1, 1.2, w, h);
            r(p, INK, -0.7, -0.7, w + 1.4, h + 1.4);
            r(p, base, 0, 0, w, h);
            for (int i = 0; i < (int) (w / 4); i++) if (hash(i, (int) x * 7 + (selected ? 1 : 0)) % 3 == 0) r(p, new Color(0, 0, 0, 70), i * 4 + 1, 1, 2.2, h - 2);   // grain
            r(p, enabled ? (selected ? BRONZE_LIGHT : BRONZE) : new Color(70, 62, 60), 0, 0, w, 0.7);
            r(p, enabled ? (selected ? new Color(200, 70, 50) : new Color(110, 78, 40)) : new Color(50, 44, 42), 0, h - 0.7, w, 0.7);
            r(p, new Color(0, 0, 0, 90), 0, 0.7, w, 1.3);
            batek(p, 1.2, h - 2.6, 9, 1.4, selected ? warm(BLOOD) : warm(new Color(90, 20, 26)));                    // tribal triangles at both ends
            batek(p, w - 10.2, h - 2.6, 9, 1.4, selected ? warm(BLOOD) : warm(new Color(90, 20, 26)));
            r(p, enabled ? BRONZE : new Color(70, 62, 60), -0.3, h / 2 - 0.7, 1.2, 1.4);                  // rivets
            r(p, enabled ? BRONZE : new Color(70, 62, 60), w - 0.9, h / 2 - 0.7, 1.2, 1.4);
        });
        draw(g, img, x - 2, y - 2, w + 4, h + 4);
        if (selected && enabled) {                                                                      // a flickering ember edge
            double fl = 0.6 + 0.4 * Math.sin(tick * 0.21) * Math.sin(tick * 0.093 + 1) + 0.15 * ((hash((int) (tick / 3), 5) % 100) / 100.0);
            g.setColor(new Color(EMBER.getRed(), EMBER.getGreen(), EMBER.getBlue(), (int) (Math.max(0, Math.min(1, fl)) * (80 + 110 * dread()))));
            g.fill(new Rectangle2D.Double(x, y + h - 0.7, w, 0.7));
            g.fill(new Rectangle2D.Double(x, y, w, 0.5));
            g.setColor(new Color(EMBER.getRed(), EMBER.getGreen(), EMBER.getBlue(), (int) (Math.max(0, Math.min(1, fl)) * 40)));
            g.fill(new Rectangle2D.Double(x - 3, y - 2, w + 6, h + 4));
        }
    }

    /** A chamfered square (corners cut off): the shape of a slot. */
    private static java.awt.Shape cut(double x, double y, double w, double h, double c) {
        java.awt.geom.Path2D.Double p = new java.awt.geom.Path2D.Double();
        p.moveTo(x + c, y); p.lineTo(x + w - c, y); p.lineTo(x + w, y + c); p.lineTo(x + w, y + h - c);
        p.lineTo(x + w - c, y + h); p.lineTo(x + c, y + h); p.lineTo(x, y + h - c); p.lineTo(x, y + c); p.closePath();
        return p;
    }

    /** Fills a shape with horizontal strips blending from colour a (top) to colour b (bottom), inside the box y0..y1. */
    private static void vgrad(Graphics2D p, java.awt.Shape clip, double x, double y0, double w, double y1, Color a, Color b) {
        java.awt.Shape old = p.getClip();
        p.clip(clip);
        for (double k = y0; k < y1; k += 0.4) { p.setColor(blend(a, b, (k - y0) / (y1 - y0))); p.fill(new Rectangle2D.Double(x, k, w, 0.45)); }
        p.setClip(old);
    }

    /**
     * A premium item slot (HUD): a polished bronze rim with a real metal gradient (bright lip on top, deep shade below), a thin gold inner
     * line, a smoked-glass well with a soft diagonal sheen and inner shadow, little diamonds on the corners and a gem set into the bottom
     * edge. Cut corners keep it in the pixel-art language of the game. Painted once, then copied (the HUD adds glow and cooldown on top).
     */
    public static void slot(Graphics2D g, double x, double y, double size) {
        BufferedImage img = paint(tag() + "S" + Math.round(size * 2), size + 8, size + 8, p -> {
            p.translate(4, 4);
            double c = 2.0;
            p.setColor(new Color(0, 0, 0, 105)); p.fill(cut(0.2, 1.0, size + 1.2, size + 1.2, c + 0.6));        // soft shadow
            p.setColor(lit(INK)); p.fill(cut(-1.6, -1.6, size + 3.2, size + 3.2, c + 1.2));                       // dark outline
            vgrad(p, cut(-1.2, -1.2, size + 2.4, size + 2.4, c + 1.0), -1.2, -1.2, size + 2.4, size + 1.2,        // the metal rim
                    new Color(250, 214, 140), new Color(92, 60, 28));
            p.setColor(lit(new Color(34, 22, 14))); p.fill(cut(-0.15, -0.15, size + 0.3, size + 0.3, c + 0.1));  // dark groove inside the rim
            p.setColor(blend(new Color(190, 142, 70), new Color(120, 86, 40), 0.4)); p.fill(cut(0.2, 0.2, size - 0.4, size - 0.4, c));   // gold inner line
            vgrad(p, cut(0.7, 0.7, size - 1.4, size - 1.4, c - 0.3), 0.7, 0.7, size - 1.4, size - 0.7,            // the glass well
                    lit(new Color(28, 20, 18)), lit(new Color(62, 44, 34)));
            java.awt.Shape old = p.getClip();
            p.clip(cut(0.7, 0.7, size - 1.4, size - 1.4, c - 0.3));
            r(p, new Color(0, 0, 0, 120), 0, 0, size, 1.8);                                                     // inner shadow top and left
            r(p, new Color(0, 0, 0, 80), 0, 0, 1.6, size);
            java.awt.geom.Path2D.Double sheen = new java.awt.geom.Path2D.Double();                                // a faint diagonal glint
            sheen.moveTo(0.7, 0.7); sheen.lineTo(size * 0.62, 0.7); sheen.lineTo(0.7, size * 0.62); sheen.closePath();
            p.setColor(new Color(255, 240, 210, 22)); p.fill(sheen);
            r(p, new Color(255, 226, 160, 36), 0, size - 1.4, size, 1.4);                                         // light gathering at the bottom
            p.setClip(old);
            for (double[] k : new double[][] { { c * 0.5, c * 0.5 }, { size - c * 0.5, c * 0.5 }, { c * 0.5, size - c * 0.5 }, { size - c * 0.5, size - c * 0.5 } }) {   // corner diamonds
                java.awt.geom.Path2D.Double d = new java.awt.geom.Path2D.Double();
                d.moveTo(k[0], k[1] - 1.5); d.lineTo(k[0] + 1.5, k[1]); d.lineTo(k[0], k[1] + 1.5); d.lineTo(k[0] - 1.5, k[1]); d.closePath();
                p.setColor(lit(INK)); p.fill(d);
                p.setColor(new Color(255, 232, 170)); p.fill(new Rectangle2D.Double(k[0] - 0.6, k[1] - 0.6, 1.2, 1.2));
            }
            Color gem = warm(new Color(190, 30, 44));                                                              // the gem in the bottom edge
            r(p, lit(INK), size / 2 - 2.2, size - 0.9, 4.4, 2.2);
            r(p, BRONZE_LIGHT, size / 2 - 1.8, size - 0.6, 3.6, 1.4);
            r(p, gem, size / 2 - 0.9, size - 0.5, 1.8, 1.0);
            r(p, new Color(255, 255, 255, 190), size / 2 - 0.9, size - 0.5, 0.6, 0.5);
        });
        draw(g, img, x - 4, y - 4, size + 8, size + 8);
    }

    /** A tiny dark chip INSIDE the top left corner of a slot that shows the key to press. */
    public static void keycap(Graphics2D g, double x, double y, String label, double ps) {
        double w = sugilanon.menu.MenuFont.width(label, ps, 1.0) + 2.4, h = 5.0 * ps / 0.5 * 0.5 + 1.4;
        r(g, new Color(8, 5, 6, 200), x, y, w, h);
        r(g, new Color(176, 134, 74, 200), x, y + h - 0.4, w, 0.4);
        sugilanon.menu.MenuFont.draw(g, label, x + 1.2, y + 0.9, ps, new Color(240, 226, 192), 1.0);
    }

    /** A small count (ammo, potions) in the lower right corner INSIDE a slot. */
    public static void badge(Graphics2D g, double right, double bottom, String text, boolean low) {
        double ps = 0.55, w = sugilanon.menu.MenuFont.width(text, ps, 1.0) + 2.2, h = 4.6, x = right - w, y = bottom - h;
        r(g, new Color(8, 5, 6, 215), x, y, w, h);
        r(g, low ? new Color(206, 70, 70, 220) : new Color(176, 134, 74, 220), x, y + h - 0.4, w, 0.4);
        sugilanon.menu.MenuFont.draw(g, text, x + 1.1, y + 0.9, ps, low ? new Color(255, 150, 140) : new Color(246, 240, 226), 1.0);
    }

    /** A frame for a bar (mana, experience, boss health): bevelled bronze (bright on top, dark below) with jewelled end caps. */
    public static void barFrame(Graphics2D g, double x, double y, double w, double h) {
        r(g, new Color(0, 0, 0, 110), x - 0.6, y - 0.3, w + 2.2, h + 2.4);                               // shadow
        r(g, INK, x - 1.3, y - 1.3, w + 2.6, h + 2.6);
        r(g, BRONZE_LIGHT, x - 1.0, y - 1.0, w + 2.0, 0.55);                                              // top light
        r(g, BRONZE, x - 1.0, y + h + 0.45, w + 2.0, 0.55);                                               // bottom shade
        r(g, new Color(104, 70, 34), x - 1.0, y + h + 0.8, w + 2.0, 0.25);
        Color gem = warm(new Color(190, 30, 44));
        for (int side = 0; side < 2; side++) {                                                            // end caps with a gem
            double cx = side == 0 ? x - 2.0 : x + w + 0.6;
            r(g, INK, cx - 0.4, y - 1.8, 2.8, h + 3.6);
            r(g, BRONZE_LIGHT, cx, y - 1.4, 2.0, 0.6);
            r(g, BRONZE, cx, y - 0.8, 2.0, h + 1.6);
            r(g, new Color(104, 70, 34), cx, y + h + 0.4, 2.0, 0.5);
            if (h >= 2.5) { r(g, gem, cx + 0.4, y + h / 2 - 0.6, 1.2, 1.2); r(g, new Color(255, 255, 255, 180), cx + 0.4, y + h / 2 - 0.6, 0.5, 0.5); }
        }
    }

    /** Dark red edges that pulse like a heartbeat (low health) or flash (hurt). strength 0..1. */
    public static void bloodEdges(Graphics2D g, double w, double h, double strength, long tick, boolean beat) {
        if (strength <= 0.01) return;
        double beatNow = Math.max(0, Math.sin(tick * 0.16)) * Math.max(0, Math.sin(tick * 0.16 + 0.9));      // "lub-dub" 0..1
        double pulse = beat ? 0.3 + 0.7 * Math.min(1, beatNow * 2.2) : 1;
        int a = (int) Math.max(0, Math.min(255, 105 * strength * pulse));
        double t = beat ? 24 + 8 * pulse : 30;
        Color c0 = new Color(120, 6, 14, a), c1 = new Color(120, 6, 14, 0);
        g.setPaint(new GradientPaint(0, 0, c0, 0, (float) t, c1)); g.fill(new Rectangle2D.Double(0, 0, w, t));
        g.setPaint(new GradientPaint(0, (float) h, c0, 0, (float) (h - t), c1)); g.fill(new Rectangle2D.Double(0, h - t, w, t));
        g.setPaint(new GradientPaint(0, 0, c0, (float) t, 0, c1)); g.fill(new Rectangle2D.Double(0, 0, t, h));
        g.setPaint(new GradientPaint((float) w, 0, c0, (float) (w - t), 0, c1)); g.fill(new Rectangle2D.Double(w - t, 0, t, h));
        g.setPaint(null);
    }
}

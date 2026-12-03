package sugilanon.menu;

import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.art.*;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * LIBRO NI LOLA: an open book of old parchment. The left page is a grid of every creature; the ones Bokbok has not met yet are
 * only a black SHADOW with a QUESTION MARK. The right page tells about the chosen creature (picture, weakness, a story from Lola).
 */
public final class MenuBook {
    private static final int VIEW_W = World.VIEW_W, VIEW_H = World.VIEW_H;
    private static final int COLS = 3;
    private static final double CELL = 34, GAP = 3;
    private static final Color INK = new Color(62, 38, 26), INK_LIGHT = new Color(112, 82, 58), PAPER_SHADOW = new Color(176, 146, 104, 150);

    private MenuBook() { }

    private static int hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h ^= h >>> 13; h *= 0x5bd1e995;
        return (h ^ (h >>> 15)) & 0x7fffffff;
    }

    private static void rect(Graphics2D g, Color c, double x, double y, double w, double h) { g.setColor(c); g.fill(new Rectangle2D.Double(x, y, w, h)); }

    public static int getColumns() { return COLS; }

    // ------------------------------------------------------------------ the book itself
    private static java.awt.image.BufferedImage bookImg;

    private static int mixc(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), gg = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | gg << 8 | bl;
    }

    private static double noise(double x, double y, int seed) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        double fx = x - ix, fy = y - iy, ux = fx * fx * (3 - 2 * fx), uy = fy * fy * (3 - 2 * fy);
        double a = (hash(ix + seed, iy) % 1000) / 1000.0, b = (hash(ix + 1 + seed, iy) % 1000) / 1000.0, c = (hash(ix + seed, iy + 1) % 1000) / 1000.0, d = (hash(ix + 1 + seed, iy + 1) % 1000) / 1000.0;
        return (a * (1 - ux) + b * ux) * (1 - uy) + (c * (1 - ux) + d * ux) * uy;
    }

    /**
     * The whole open book painted once at the size of the game buffer (1280 x 720): worn leather with grain and scuffs, an embossed gold border with
     * filigree corners and studs, the stacked edges of the paper, aged parchment (fibres, foxing, water stains, shadow curving into the gutter),
     * a stitched spine, ink frames with curls and a candle-lit vignette. Only the ribbon and the candle glow move.
     */
    private static synchronized java.awt.image.BufferedImage book() {
        if (bookImg != null) return bookImg;
        final int W = VIEW_W * 4, H = VIEW_H * 4;
        java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(W, H, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        final int cx0 = 72, cy0 = 32, cx1 = 1208, cy1 = 680;
        for (int k = 0; k < 26; k++) { g.setColor(new Color(0, 0, 0, 7)); g.fillRect(cx0 + 6 - k, cy0 + 14 - k, cx1 - cx0 + 2 * k, cy1 - cy0 + 2 * k); }       // the book's shadow on the table
        for (int y = cy0; y < cy1; y++) for (int x = cx0; x < cx1; x++) {                                                                                      // leather
            double n = noise(x / 3.0, y / 3.0, 1) * 0.5 + noise(x / 11.0, y / 11.0, 2) * 0.5, grain = (hash(x, y) % 13 - 6) / 255.0;
            int d = Math.min(Math.min(x - cx0, cx1 - 1 - x), Math.min(y - cy0, cy1 - 1 - y));
            double wear = Math.max(0, 1 - d / 22.0) * noise(x / 5.0, y / 5.0, 3);
            int base = mixc(0x1E100C, 0x4E2C20, n * 0.85 + grain * 4);
            im.setRGB(x, y, 0xFF000000 | mixc(base, 0x8A5C3A, wear * 0.85));
        }
        int[] gold = { 0xFFE08C, 0xD6AA5A, 0x78542C };
        g.setStroke(new java.awt.BasicStroke(3));
        for (int pass = 0; pass < 3; pass++) {                                                                                                                  // embossed double border: dark, gold, bright edge
            int inset = pass == 0 ? 15 : pass == 1 ? 14 : 13, col = pass == 0 ? gold[2] : pass == 1 ? gold[1] : gold[0];
            if (pass == 2) g.setStroke(new java.awt.BasicStroke(1));
            g.setColor(new Color(col)); g.drawRect(cx0 + inset, cy0 + inset, cx1 - cx0 - 2 * inset, cy1 - cy0 - 2 * inset);
        }
        g.setStroke(new java.awt.BasicStroke(2)); g.setColor(new Color(gold[2])); g.drawRect(cx0 + 23, cy0 + 23, cx1 - cx0 - 46, cy1 - cy0 - 46);
        for (int c = 0; c < 4; c++) {                                                                                                                          // filigree corners
            int ox = c % 2 == 0 ? cx0 + 14 : cx1 - 14, oy = c < 2 ? cy0 + 14 : cy1 - 14, sx = c % 2 == 0 ? 1 : -1, sy = c < 2 ? 1 : -1;
            g.setStroke(new java.awt.BasicStroke(3)); g.setColor(new Color(gold[1]));
            for (int r = 18; r <= 36; r += 9) g.drawArc(sx > 0 ? ox - r : ox - r, sy > 0 ? oy - r : oy - r, r * 2, r * 2, (sx > 0 ? (sy > 0 ? 270 : 0) : (sy > 0 ? 180 : 90)), 90);
            g.setColor(new Color(gold[0])); g.fillOval(ox + sx * 7 - 4, oy + sy * 7 - 4, 9, 9); g.setColor(new Color(gold[2])); g.fillOval(ox + sx * 7 - 1, oy + sy * 7 - 1, 4, 4);
            for (int k = 1; k <= 3; k++) { g.setColor(new Color(gold[0])); g.fillRect(ox + sx * (24 + k * 12) - 2, oy + sy * 7 - 1, 5, 3); g.fillRect(ox + sx * 7 - 1, oy + sy * (24 + k * 12) - 2, 3, 5); }
        }
        final int lx0 = 96, lx1 = 632, rx0 = 648, rx1 = 1184, py0 = 56, py1 = 656;
        for (int k = 0; k < 22; k++) {                                                                                                                          // stacked page edges (the thickness of the paper) below and on the outer sides
            int col = k % 2 == 0 ? 0xE2C48C : 0xB8946A, dim = mixc(col, 0x3A2412, k / 40.0);
            g.setColor(new Color(dim)); g.fillRect(lx0 - 6 + (k % 3), py1 + k - 2, lx1 - lx0 + 6, 1); g.fillRect(rx0, py1 + k - 2, rx1 - rx0 + 6 - (k % 3), 1);
            g.fillRect(lx0 - 6 - k * 0 + (k % 2) - 4 - (k / 6), py0 + 6, 1, py1 - py0 - 4);
            g.fillRect(rx1 + 4 + (k / 6) - (k % 2), py0 + 6, 1, py1 - py0 - 4);
        }
        for (int side = 0; side < 2; side++) {                                                                                                                  // the two pages
            int x0 = side == 0 ? lx0 : rx0, x1 = side == 0 ? lx1 : rx1;
            for (int y = py0; y < py1; y++) for (int x = x0; x < x1; x++) {
                int d = Math.min(Math.min(x - x0, x1 - 1 - x), Math.min(y - py0, py1 - 1 - y));
                double edge = Math.min(1, d / 70.0), gut = Math.max(0, 1 - (side == 0 ? (lx1 - 1 - x) : (x - rx0)) / 90.0);
                double n = noise(x / 2.5, y / 2.5, 5) * 0.4 + noise(x / 30.0, y / 30.0, 6) * 0.6;
                int col = mixc(0xAA7E50, 0xEDD8AC, Math.pow(edge, 0.65));
                col = mixc(col, 0xD2B27C, (n - 0.5) * 0.9 + 0.1);
                col = mixc(col, 0x6A4424, gut * gut * 0.45);
                if (noise(x / 55.0, y / 55.0, 9) > 0.66) col = mixc(col, 0xA67A44, 0.28);                                                                        // water stains
                im.setRGB(x, y, 0xFF000000 | col);
            }
            for (int i = 0; i < 340; i++) {                                                                                                                      // paper fibres
                int fx = x0 + 6 + hash(i, 11 + side) % (x1 - x0 - 12), fy = py0 + 6 + hash(i, 13 + side) % (py1 - py0 - 12), len = 4 + hash(i, 17) % 9;
                g.setColor(new Color(120, 84, 48, 34)); g.drawLine(fx, fy, fx + len, fy + (hash(i, 19) % 5) - 2);
            }
            for (int i = 0; i < 46; i++) {                                                                                                                       // foxing: little brown age spots
                int fx = x0 + 10 + hash(i, 23 + side) % (x1 - x0 - 20), fy = py0 + 10 + hash(i, 29 + side) % (py1 - py0 - 20), r = 2 + hash(i, 31) % 5;
                g.setColor(new Color(150, 100, 52, 38)); g.fillOval(fx - r, fy - r, r * 2, r * 2);
            }
            g.setStroke(new java.awt.BasicStroke(2)); g.setColor(new Color(96, 62, 36, 150));                                                                  // an ink frame with curled corners
            g.drawRect(x0 + 12, py0 + 12, x1 - x0 - 24, py1 - py0 - 24);
            g.setStroke(new java.awt.BasicStroke(1)); g.setColor(new Color(96, 62, 36, 120)); g.drawRect(x0 + 18, py0 + 18, x1 - x0 - 36, py1 - py0 - 36);
            for (int c = 0; c < 4; c++) {
                int ox = c % 2 == 0 ? x0 + 12 : x1 - 12, oy = c < 2 ? py0 + 12 : py1 - 12, sx = c % 2 == 0 ? 1 : -1, sy = c < 2 ? 1 : -1;
                g.setStroke(new java.awt.BasicStroke(2)); g.setColor(new Color(110, 24, 28, 190));
                g.drawArc(sx > 0 ? ox : ox - 24, sy > 0 ? oy : oy - 24, 24, 24, (sx > 0 ? (sy > 0 ? 90 : 180) : (sy > 0 ? 0 : 270)), 90);
                g.fillRect(ox + sx * 14 - 2, oy + sy * 14 - 2, 4, 4);
            }
        }
        int[] sp = { 0x2C1812, 0x120A08, 0x3A2218 };                                                                                                            // the spine in the middle, with gold stitches
        for (int x = lx1; x < rx0; x++) for (int y = py0 - 14; y < py1 + 14; y++) im.setRGB(x, y, 0xFF000000 | mixc(sp[0], sp[1], Math.abs(x - 640) / 9.0));
        for (int y = py0; y < py1; y += 38) { g.setColor(new Color(gold[1])); g.drawLine(636, y, 644, y + 8); g.drawLine(644, y, 636, y + 8); g.setColor(new Color(gold[2])); g.fillRect(639, y + 3, 2, 2); }
        g.setPaint(new java.awt.RadialGradientPaint(640f, 360f, 760f, new float[] { 0.45f, 1f }, new Color[] { new Color(20, 10, 4, 0), new Color(14, 6, 2, 150) }));      // candle-lit vignette
        g.fillRect(0, 0, W, H);
        g.dispose();
        bookImg = im;
        return im;
    }

    private static void drawBookBody(Graphics2D g, long tick) {
        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(book(), 0, 0, VIEW_W, VIEW_H, null);
        if (old != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
        double flick = 0.5 + 0.5 * Math.sin(tick * 0.07) * Math.sin(tick * 0.031 + 1.0);                       // a candle flickering off-screen: the light on the pages breathes
        g.setPaint(new java.awt.RadialGradientPaint(160f, 80f, 170f, new float[] { 0f, 1f }, new Color[] { new Color(255, 214, 140, (int) (16 + 18 * flick)), new Color(255, 214, 140, 0) }));
        g.fill(new Rectangle2D.Double(24, 14, 272, 150));
        g.setPaint(null);
        double sway = 5 * Math.sin(tick * 0.04);
        rect(g, new Color(96, 14, 22), 284, 12, 4, 38 + sway);                                                  // the silk ribbon bookmark, swaying a little
        rect(g, new Color(140, 28, 38), 284.4, 12, 1.2, 38 + sway);
        rect(g, new Color(214, 170, 90), 284, 49.4 + sway, 4, 0.8);
        g.setColor(new Color(96, 14, 22)); g.fill(new java.awt.geom.Path2D.Double() {{ moveTo(284, 50.2 + sway); lineTo(288, 50.2 + sway); lineTo(288, 54 + sway); lineTo(286, 52 + sway); lineTo(284, 54 + sway); closePath(); }});
    }

    /** A label and its value: on one line if they fit, otherwise the value goes on the next line. Returns the next y. */
    private static double field(Graphics2D g, String label, String value, double x, double y, double width) {
        double ps = 0.72, lw = MenuFont.width(label + " ", ps, 1.2);
        if (lw + MenuFont.width(value, ps, 1.2) <= width) {
            MenuFont.draw(g, label, x, y, ps, INK_LIGHT, 1.2);
            MenuFont.draw(g, value, x + lw, y, ps, INK, 1.2);
            return y + 8;
        }
        MenuFont.draw(g, label, x, y, ps, INK_LIGHT, 1.2);
        MenuFont.draw(g, value, x + 3, y + 7, ps, INK, 1.2);
        return y + 15;
    }

    /** A framed picture box: ink line, thin gold line inside, small gold studs at the corners. */
    private static void picFrame(Graphics2D g, double x, double y, double w, double h) {
        rect(g, new Color(46, 28, 18), x - 0.8, y - 0.8, w + 1.6, h + 1.6);
        rect(g, new Color(168, 128, 64), x - 0.2, y - 0.2, w + 0.4, h + 0.4);
        rect(g, new Color(54, 34, 22), x + 0.3, y + 0.3, w - 0.6, h - 0.6);
        rect(g, new Color(208, 176, 120, 235), x + 0.8, y + 0.8, w - 1.6, h - 1.6);
        rect(g, new Color(100, 66, 36, 90), x + 0.8, y + 0.8, w - 1.6, 1.4);                                      // inner shadow like a recessed plate
        rect(g, new Color(100, 66, 36, 60), x + 0.8, y + 0.8, 1.2, h - 1.6);
        for (double[] c : new double[][] { { x, y }, { x + w, y }, { x, y + h }, { x + w, y + h } }) { rect(g, new Color(255, 224, 140), c[0] - 1, c[1] - 1, 2, 2); rect(g, new Color(120, 84, 40), c[0] - 0.4, c[1] - 0.4, 0.8, 0.8); }
    }

    /** An ink flourish under a heading: a line that thins to both sides with a small diamond in the middle. */
    private static void flourish(Graphics2D g, double cx, double y, double halfWidth) {
        rect(g, new Color(120, 24, 30), cx - halfWidth, y, halfWidth * 2, 0.7);
        rect(g, new Color(120, 24, 30, 140), cx - halfWidth * 0.7, y + 1.4, halfWidth * 1.4, 0.4);
        g.setColor(new Color(120, 24, 30));
        g.fill(new java.awt.geom.Path2D.Double() {{ moveTo(cx, y - 2); lineTo(cx + 2, y + 0.35); lineTo(cx, y + 2.7); lineTo(cx - 2, y + 0.35); closePath(); }});
        rect(g, new Color(214, 170, 90), cx - 0.5, y - 0.5, 1, 1.7);
    }

    // ------------------------------------------------------------------ a creature picture
    private static void drawCreature(Graphics2D g, Bestiary.Entry e, boolean found, double cx, double cy, double scale, long tick, boolean outline) {
        CreatureSheet cs = CreatureSheet.get(e.sheet);
        if (cs == null) return;
        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int frame = cs.clip("idle").frameAt((int) tick);
        double x = cx - 8 * scale, y = cy - 8 * scale;
        Sprite s = cs.getSprite();
        if (found) {
            if (outline) {
                Composite oc = g.getComposite();
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f + 0.2f * (float) Math.sin(tick * 0.1)));
                s.silhouette(0xD02820).draw(g, x - 0.6, y, frame, true, false, scale);
                s.silhouette(0xD02820).draw(g, x + 0.6, y, frame, true, false, scale);
                g.setComposite(oc);
            }
            s.draw(g, x, y, frame, true, false, scale);
        } else {
            s.silhouette(0x2A1C12).draw(g, x, y, frame, true, false, scale);                       // only a black shadow
        }
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old != null ? old : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    private static List<String> wrap(String text, int maxChars) {
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String w : text.split(" ")) {
            if (cur.length() + w.length() + (cur.length() > 0 ? 1 : 0) > maxChars) { lines.add(cur.toString()); cur.setLength(0); }
            if (cur.length() > 0) cur.append(' ');
            cur.append(w);
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines;
    }

    // ------------------------------------------------------------------ the whole screen
    public static void draw(Graphics2D g, int selected, long tick) { draw(g, selected, tick, null); }

    /** pick = called with the number of the creature when the cursor is over it or clicks it. */
    public static void draw(Graphics2D g, int selected, long tick, java.util.function.IntConsumer pick) {
        MenuBackground.draw(g, tick);
        rect(g, new Color(0, 0, 0, 165), 0, 0, VIEW_W, VIEW_H);
        drawBookBody(g, tick);
        List<Bestiary.Entry> list = Bestiary.entries();

        // ---- left page: title and the grid
        MenuFont.draw(g, "LIBRO NI LOLA", 31, 20, 1.45, INK, 1.4);
        flourish(g, 70, 32.6, 39);
        double gx = 31, gy = 38;
        for (int i = 0; i < list.size(); i++) {
            Bestiary.Entry e = list.get(i);
            boolean found = Bestiary.isDiscovered(e.id), sel = i == selected;
            double x = gx + (i % COLS) * (CELL + GAP), y = gy + (i / COLS) * (CELL + GAP);
            picFrame(g, x, y, CELL, CELL);
            if (!found) rect(g, new Color(120, 90, 56, 120), x + 0.8, y + 0.8, CELL - 1.6, CELL - 1.6);
            if (pick != null) { final int ci = i; sugilanon.core.Pointer.hot(x, y, CELL, CELL, () -> pick.accept(ci), () -> pick.accept(ci)); }
            Composite oc = g.getComposite();
            g.setClip(new Rectangle2D.Double(x + 1, y + 1, CELL - 2, CELL - 2));
            drawCreature(g, e, found, x + CELL / 2, y + CELL / 2 + 1, 1.9, tick / 2, false);
            g.setClip(null);
            g.setComposite(oc);
            if (!found) {                                                                         // the question mark over the shadow
                double qs = 2.3, qw = MenuFont.width("?", qs, 0);
                MenuFont.drawShadow(g, "?", x + (CELL - qw) / 2, y + (CELL - MenuFont.GLYPH_H * qs) / 2, qs, new Color(214, 190, 150), new Color(40, 24, 14), 0);
            }
            if (sel) {
                double pulse = 0.55 + 0.45 * Math.sin(tick * 0.12);
                g.setColor(new Color(200, 140, 30, (int) (170 + 85 * pulse)));
                g.setStroke(new java.awt.BasicStroke(1.4f));
                g.draw(new Rectangle2D.Double(x - 0.8, y - 0.8, CELL + 1.6, CELL + 1.6));
                g.setStroke(new java.awt.BasicStroke(1f));
            }
        }
        String prog = "FOUND " + Bestiary.count() + " OF " + Bestiary.total();
        MenuFont.draw(g, prog, 31, 154, 1.0, INK, 1.5);

        // ---- right page: the chosen creature
        Bestiary.Entry e = list.get(Math.max(0, Math.min(selected, list.size() - 1)));
        boolean found = Bestiary.isDiscovered(e.id);
        double px = 172, pw = 114;
        String name = found ? e.name : "??????";
        MenuFont.drawCentered(g, name, px + pw / 2, 20, name.length() > 11 ? 1.2 : 1.5, INK, new Color(176, 146, 104, 120), 1.4);
        flourish(g, px + pw / 2, 32.6, 32);
        picFrame(g, px + 22, 36, pw - 44, 46);
        g.setClip(new Rectangle2D.Double(px + 23, 37, pw - 46, 44));
        drawCreature(g, e, found, px + pw / 2, 59, e.id.contains("kapre") || e.id.contains("lord") ? 2.5 : 2.9, tick / 2, found && (e.id.equals("kapre") || e.id.equals("tikbalang_lord")));
        g.setClip(null);
        if (!found) {
            double qs = 4.0, qw = MenuFont.width("?", qs, 0);
            MenuFont.drawShadow(g, "?", px + (pw - qw) / 2, 59 - MenuFont.GLYPH_H * qs / 2, qs, new Color(214, 190, 150), new Color(40, 24, 14), 0);
        }
        double ty = 87, maxY = 160;
        if (found) {
            MenuFont.draw(g, e.kind, px + pw / 2 - MenuFont.width(e.kind, 0.8, 1.3) / 2, ty, 0.8, new Color(120, 24, 30), 1.3);
            ty += 9;
            ty = field(g, "WEAK TO:", e.weakness, px + 2, ty, pw - 4);
            ty = field(g, "FOUND IN:", e.found, px + 2, ty, pw - 4);
            ty += 3;
            rect(g, new Color(120, 24, 30, 90), px + 2, ty - 1.6, pw - 4, 0.5);
            for (String line : wrap(e.lore, 25)) { if (ty > maxY - 5) break; MenuFont.draw(g, line, px + 2, ty, 0.68, INK, 1.1); ty += 6.8; }
        } else {
            MenuFont.draw(g, "NOT DISCOVERED YET", px + pw / 2 - MenuFont.width("NOT DISCOVERED YET", 0.8, 1.3) / 2, ty, 0.8, new Color(120, 24, 30), 1.3);
            ty += 12;
            for (String line : wrap("LOLA HAS NOT SEEN THIS ONE. KEEP EXPLORING SUGILANON AND IT WILL BE WRITTEN IN HERE.", 25)) { MenuFont.draw(g, line, px + 2, ty, 0.68, INK, 1.1); ty += 6.8; }
        }
        MenuFont.drawShadow(g, "ARROWS CHOOSE    ESC BACK", VIEW_W / 2.0 - MenuFont.width("ARROWS CHOOSE    ESC BACK", 0.8, 1.3) / 2, VIEW_H - 8, 0.8, new Color(220, 205, 170), MenuStyle.TEXT_SHADOW, 1.3);
    }
}

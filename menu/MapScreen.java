package sugilanon.menu;

import sugilanon.enemy.Enemy;
import sugilanon.entity.Dwende;
import sugilanon.entity.Portal;
import sugilanon.player.Player;
import sugilanon.world.Level;
import sugilanon.world.World;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/**
 * THE MAP (key M while playing), drawn like the old chart of a forest explorer, in the same aged style as the Libro ni Lola:
 * a worn leather board with gold filigree, a deckled sheet of stained parchment with creases, a graduated ink border, a title cartouche and a compass rose.
 * The ground is inked and hatched; floating ledges are cross-hatched stone; parts Bokbok has not been near are hidden under sepia clouds.
 * Gold arrow = Bokbok, wax seal = the portal, little red mushroom = the dwende (a check when his gift was taken), red dots = creatures, skull = the boss.
 * The sheet and the chart are painted once and cached (the chart again only when more of the area is discovered), so drawing the map is cheap.
 */
public final class MapScreen {
    private static final int VIEW_W = World.VIEW_W, VIEW_H = World.VIEW_H;
    private static final Color INK = new Color(62, 38, 26), INK_LIGHT = new Color(112, 82, 58);
    private static final double BX = 22, BY = 46, BW = VIEW_W - 44, BH = 72;               // the chart box in game units

    private static BufferedImage sheetImg, chartImg;
    private static Level chartLevel;
    private static int chartSeen = -1;

    private MapScreen() { }

    private static void rect(Graphics2D g, Color c, double x, double y, double w, double h) { g.setColor(c); g.fill(new Rectangle2D.Double(x, y, w, h)); }
    private static int hash(int a, int b) { int h = a * 73856093 ^ b * 19349663; h ^= h >>> 13; h *= 0x5bd1e995; return (h ^ (h >>> 15)) & 0x7fffffff; }
    private static int mixc(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        return (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t) << 16 | (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t) << 8 | (int) ((a & 255) * (1 - t) + (b & 255) * t);
    }
    private static double noise(double x, double y, int seed) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        double fx = x - ix, fy = y - iy, ux = fx * fx * (3 - 2 * fx), uy = fy * fy * (3 - 2 * fy);
        double a = (hash(ix + seed, iy) % 1000) / 1000.0, b = (hash(ix + 1 + seed, iy) % 1000) / 1000.0, c = (hash(ix + seed, iy + 1) % 1000) / 1000.0, d = (hash(ix + 1 + seed, iy + 1) % 1000) / 1000.0;
        return (a * (1 - ux) + b * ux) * (1 - uy) + (c * (1 - ux) + d * ux) * uy;
    }

    // ================================================================== the sheet (painted once)
    private static synchronized BufferedImage sheet() {
        if (sheetImg != null) return sheetImg;
        final int W = VIEW_W * 4, H = VIEW_H * 4;
        BufferedImage im = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {                                                   // the leather board
            double n = noise(x / 3.0, y / 3.0, 1) * 0.5 + noise(x / 12.0, y / 12.0, 2) * 0.5, gr = (hash(x, y) % 13 - 6) / 255.0;
            int d = Math.min(Math.min(x, W - 1 - x), Math.min(y, H - 1 - y));
            im.setRGB(x, y, 0xFF000000 | mixc(mixc(0x1C0F0B, 0x4C2A1E, n * 0.85 + gr * 4), 0x8A5C3A, Math.max(0, 1 - d / 20.0) * noise(x / 5.0, y / 5.0, 3) * 0.8));
        }
        int[] gold = { 0xFFE08C, 0xD6AA5A, 0x78542C };
        g.setStroke(new BasicStroke(3)); g.setColor(new Color(gold[2])); g.drawRect(14, 14, W - 29, H - 29);
        g.setStroke(new BasicStroke(1)); g.setColor(new Color(gold[0])); g.drawRect(12, 12, W - 25, H - 25);
        g.setStroke(new BasicStroke(2)); g.setColor(new Color(gold[1])); g.drawRect(22, 22, W - 45, H - 45);
        for (int c = 0; c < 4; c++) {                                                                               // filigree corners, as on the book
            int ox = c % 2 == 0 ? 14 : W - 15, oy = c < 2 ? 14 : H - 15, sx = c % 2 == 0 ? 1 : -1, sy = c < 2 ? 1 : -1;
            g.setStroke(new BasicStroke(3)); g.setColor(new Color(gold[1]));
            for (int r = 18; r <= 36; r += 9) g.drawArc(ox - r, oy - r, r * 2, r * 2, sx > 0 ? (sy > 0 ? 270 : 0) : (sy > 0 ? 180 : 90), 90);
            g.setColor(new Color(gold[0])); g.fillOval(ox + sx * 7 - 4, oy + sy * 7 - 4, 9, 9); g.setColor(new Color(gold[2])); g.fillOval(ox + sx * 7 - 1, oy + sy * 7 - 1, 4, 4);
        }
        // ---- the parchment sheet with a deckled (uneven) edge
        final int sx0 = 56, sy0 = 50, sx1 = W - 56, sy1 = H - 50;
        for (int y = sy0 - 6; y < sy1 + 6; y++) for (int x = sx0 - 6; x < sx1 + 6; x++) {
            int d = Math.min(Math.min(x - sx0, sx1 - 1 - x), Math.min(y - sy0, sy1 - 1 - y));
            double ragged = (noise(x / 6.0, y / 6.0, 11) - 0.5) * 9 + (hash(x, y) % 5 - 2) * 0.6;
            if (d + ragged < 0) continue;
            double edge = Math.min(1, Math.max(0, d) / 90.0), n = noise(x / 2.5, y / 2.5, 5) * 0.4 + noise(x / 28.0, y / 28.0, 6) * 0.6;
            int col = mixc(0x9C6E42, 0xEEDCB0, Math.pow(edge, 0.6));                                                 // aged brown edges fading to clean paper
            col = mixc(col, 0xD2B27C, (n - 0.5) * 0.9 + 0.12);
            if (noise(x / 60.0, y / 60.0, 9) > 0.64) col = mixc(col, 0xA67A44, 0.3);                                 // water stains
            if (d + ragged < 4) col = mixc(col, 0x4A2E1A, 0.55);                                                     // the scorched rim
            im.setRGB(x, y, 0xFF000000 | col);
        }
        for (int i = 0; i < 520; i++) {                                                                              // fibres and foxing
            int fx = sx0 + 10 + hash(i, 11) % (sx1 - sx0 - 20), fy = sy0 + 10 + hash(i, 13) % (sy1 - sy0 - 20);
            g.setColor(new Color(120, 84, 48, 36)); g.drawLine(fx, fy, fx + 4 + hash(i, 17) % 9, fy + hash(i, 19) % 5 - 2);
        }
        for (int i = 0; i < 70; i++) {
            int fx = sx0 + 14 + hash(i, 23) % (sx1 - sx0 - 28), fy = sy0 + 14 + hash(i, 29) % (sy1 - sy0 - 28), r = 2 + hash(i, 31) % 5;
            g.setColor(new Color(150, 100, 52, 40)); g.fillOval(fx - r, fy - r, r * 2, r * 2);
        }
        g.setStroke(new BasicStroke(2));                                                                             // the creases where it was folded
        for (int k = 0; k < 2; k++) {
            int cx = k == 0 ? W / 2 : 0, cy = k == 1 ? H / 2 : 0;
            for (int t = 0; t < (k == 0 ? sy1 - sy0 : sx1 - sx0); t += 2) {
                int x = k == 0 ? cx + (int) ((noise(t / 14.0, 3, 21) - 0.5) * 3) : sx0 + t, y = k == 0 ? sy0 + t : cy + (int) ((noise(t / 14.0, 4, 22) - 0.5) * 3);
                g.setColor(new Color(110, 76, 44, 70)); g.fillRect(x, y, k == 0 ? 2 : 2, 2);
                g.setColor(new Color(255, 244, 214, 50)); g.fillRect(k == 0 ? x + 2 : x, k == 0 ? y : y + 2, 2, 2);
            }
        }
        // ---- the ink frame and graduated border of the chart
        int cx0 = (int) (BX * 4), cy0 = (int) (BY * 4), cw = (int) (BW * 4), ch = (int) (BH * 4);
        g.setColor(new Color(214, 192, 148, 150)); g.fillRect(cx0 - 6, cy0 - 6, cw + 12, ch + 12);
        g.setStroke(new BasicStroke(3)); g.setColor(INK); g.drawRect(cx0 - 10, cy0 - 10, cw + 20, ch + 20);
        g.setStroke(new BasicStroke(1)); g.drawRect(cx0 - 5, cy0 - 5, cw + 10, ch + 10);
        for (int x = cx0 - 5; x <= cx0 + cw + 5; x += 12) { int len = ((x - cx0) / 12) % 5 == 0 ? 8 : 4; g.drawLine(x, cy0 - 10, x, cy0 - 10 + len); g.drawLine(x, cy0 + ch + 10, x, cy0 + ch + 10 - len); }
        for (int y = cy0 - 5; y <= cy0 + ch + 5; y += 12) { int len = ((y - cy0) / 12) % 5 == 0 ? 8 : 4; g.drawLine(cx0 - 10, y, cx0 - 10 + len, y); g.drawLine(cx0 + cw + 10, y, cx0 + cw + 10 - len, y); }
        // ---- the cartouche: a ribbon with swallow-tail ends behind the title
        int rx0 = 300, rx1 = W - 300, ry = 62, rh = 66;
        g.setColor(new Color(120, 24, 30)); g.fillPolygon(new int[] { rx0 - 40, rx0, rx0, rx0 - 40 + 14 }, new int[] { ry + 10, ry, ry + rh, ry + rh + 10 }, 4);
        g.fillPolygon(new int[] { rx1 + 40, rx1, rx1, rx1 + 40 - 14 }, new int[] { ry + 10, ry, ry + rh, ry + rh + 10 }, 4);
        g.setColor(new Color(60, 12, 16)); g.fillPolygon(new int[] { rx0 - 40, rx0 - 26, rx0 - 40 + 14, rx0 - 40 }, new int[] { ry + 10, ry + 17, ry + rh + 10, ry + rh + 10 }, 4);
        g.setColor(new Color(146, 34, 40)); g.fillRect(rx0, ry, rx1 - rx0, rh);
        g.setColor(new Color(gold[1])); g.fillRect(rx0, ry, rx1 - rx0, 3); g.fillRect(rx0, ry + rh - 3, rx1 - rx0, 3);
        g.setColor(new Color(gold[0])); g.fillRect(rx0, ry, rx1 - rx0, 1);
        g.setColor(new Color(0, 0, 0, 50)); g.fillRect(rx0, ry + rh, rx1 - rx0, 5);
        // ---- the compass rose
        int ccx = W - 150, ccy = H - 170;
        g.setColor(new Color(214, 192, 148, 160)); g.fillOval(ccx - 62, ccy - 62, 124, 124);
        g.setStroke(new BasicStroke(2)); g.setColor(INK); g.drawOval(ccx - 62, ccy - 62, 124, 124); g.setStroke(new BasicStroke(1)); g.drawOval(ccx - 56, ccy - 56, 112, 112);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 - Math.PI / 2, len = i % 2 == 0 ? 50 : 30, wd = i % 2 == 0 ? 9 : 6;
            double ax = Math.cos(a), ay = Math.sin(a), px = -ay, py = ax;
            int[] xs = { (int) (ccx + ax * len), (int) (ccx + px * wd), (int) (ccx - px * wd) }, ys = { (int) (ccy + ay * len), (int) (ccy + py * wd), (int) (ccy - py * wd) };
            g.setColor(i % 2 == 0 ? new Color(120, 24, 30) : new Color(110, 82, 52)); g.fillPolygon(xs, ys, 3);
            g.setColor(INK); g.drawPolygon(xs, ys, 3);
        }
        g.setColor(new Color(gold[0])); g.fillOval(ccx - 5, ccy - 5, 10, 10); g.setColor(INK); g.drawOval(ccx - 5, ccy - 5, 10, 10);
        g.dispose();
        sheetImg = im;
        return im;
    }

    // ================================================================== the chart (painted again only when more is discovered)
    private static BufferedImage chart(Level lv, int cols, int rows, boolean[] seen, int seenCount, double tw, double th, double y0) {
        if (chartImg != null && chartLevel == lv && chartSeen == seenCount) return chartImg;
        int W = (int) (BW * 4), H = (int) (BH * 4);
        BufferedImage im = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        boolean[][] gr = new boolean[rows][cols];
        for (int r = rows - 1; r >= 0; r--) for (int c = 0; c < cols; c++) gr[r][c] = lv.isSolid(c, r) && (r == rows - 1 || gr[r + 1][c]);
        double sx = tw * 4, sy = th * 4, oy = (y0 - BY) * 4;
        for (int c = 0; c < cols; c++) {
            boolean known = c < seen.length && seen[c];
            for (int r = 0; r < rows; r++) {
                if (!lv.isSolid(c, r)) continue;
                int x = (int) Math.round(c * sx), y = (int) Math.round(oy + r * sy), w = (int) Math.round((c + 1) * sx) - x, h = (int) Math.round(oy + (r + 1) * sy) - y;
                if (!known) { g.setColor(new Color(160, 130, 96, 70)); g.fillRect(x, y, w, h); continue; }
                if (gr[r][c]) {
                    g.setColor(new Color(58, 36, 24)); g.fillRect(x, y, w, h);
                    g.setColor(new Color(116, 84, 56));
                    for (int k = -h; k < w; k += 5) g.drawLine(Math.max(x, x + k), k < 0 ? y - k : y, Math.min(x + w - 1, x + k + h), k < 0 ? y + h - 1 : y + h - 1 - Math.max(0, k + h - w));   // diagonal hatching
                    if (r == 0 || !lv.isSolid(c, r - 1)) {                                                             // grass tufts on top of the ground
                        g.setColor(new Color(70, 96, 44));
                        for (int k = 0; k < w; k += 5) { int hh = 2 + hash(c * 7 + k, r) % 3; g.drawLine(x + k, y, x + k - 1, y - hh); g.drawLine(x + k + 2, y, x + k + 3, y - hh); }
                    }
                } else {
                    g.setColor(new Color(150, 142, 126)); g.fillRect(x, y, w, h);
                    g.setColor(new Color(96, 88, 78));
                    for (int k = 0; k < w + h; k += 4) g.drawLine(x + Math.min(k, w - 1), y + Math.max(0, k - w + 1), x + Math.max(0, k - h + 1), y + Math.min(k, h - 1));
                    g.setColor(INK); g.drawRect(x, y, w - 1, h - 1);
                }
            }
        }
        for (int c = 0; c < cols; c++) {                                                                               // sepia clouds where nothing is known yet
            if (c < seen.length && seen[c]) continue;
            for (int k = 0; k < 2; k++) {
                int cx = (int) ((c + 0.5) * sx), cy = (int) (H * (0.2 + 0.6 * ((hash(c, k + 3) % 100) / 100.0))), rr = 14 + hash(c, k) % 14;
                g.setColor(new Color(236, 220, 180, 120)); g.fillOval(cx - rr, cy - rr / 2, rr * 2, rr);
                g.setColor(new Color(120, 90, 56, 130)); g.drawArc(cx - rr, cy - rr / 2, rr * 2, rr, 20, 150); g.drawArc(cx - rr / 2, cy - rr / 2 - 4, rr, rr / 2 + 2, 10, 160);
            }
            if (hash(c, 99) % 11 == 0) { g.setColor(new Color(110, 24, 30, 170)); g.setFont(new java.awt.Font(java.awt.Font.SERIF, java.awt.Font.BOLD, 26)); g.drawString("?", (int) (c * sx), H / 2 + 8); }
        }
        g.dispose();
        chartImg = im; chartLevel = lv; chartSeen = seenCount;
        return im;
    }

    // ================================================================== drawing
    public static void draw(Graphics2D g, World w, long tick) {
        Level lv = w.getLevel();
        Player p = w.getPlayer();
        int cols = lv.getWidthPx() / Level.TILE, rows = lv.getHeightPx() / Level.TILE;
        boolean[] seen = w.getSeenColumns();
        int seenCount = 0; for (boolean b : seen) if (b) seenCount++;
        Object oldI = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(sheet(), 0, 0, VIEW_W, VIEW_H, null);
        double tw = BW / cols, th = Math.min(BH / rows, 7.5), y0 = BY + (BH - rows * th) / 2, x0 = BX;
        g.drawImage(chart(lv, cols, rows, seen, seenCount, tw, th, y0), (int) BX, (int) BY, (int) BW, (int) BH, null);
        if (oldI != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldI);

        // ---- title on the ribbon
        String title = "MAPA NG " + lv.getName().toUpperCase();
        double ts = MenuFont.width(title, 1.15, 1.3) > 150 ? 0.95 : 1.15;
        MenuFont.drawCentered(g, title, VIEW_W / 2.0, 19.5, ts, new Color(255, 236, 190), new Color(60, 12, 16), 1.3);
        MenuFont.drawCentered(g, "SA BAGONG DIMENSYON NI BOKBOK", VIEW_W / 2.0, 29.2, 0.45, new Color(238, 200, 140), new Color(60, 12, 16), 1.2);

        // ---- the part the screen shows, then the things on the map
        double camX = w.getCameraX() / (double) Level.TILE;
        g.setColor(new Color(220, 150, 30, 210)); g.setStroke(new BasicStroke(0.8f));
        g.draw(new Rectangle2D.Double(x0 + camX * tw, y0 - 1.2, Math.min(cols - camX, VIEW_W / (double) Level.TILE) * tw, rows * th + 2.4));
        g.setStroke(new BasicStroke(1f));
        Dwende dw = w.getDwende();
        if (dw != null && known(seen, (int) (dw.getCenterX() / Level.TILE))) mushroom(g, x0 + dw.getCenterX() / Level.TILE * tw, y0 + dw.getCenterY() / Level.TILE * th, dw.isSolved());
        Portal po = w.getPortal();
        if (po != null && known(seen, (int) (po.getCenterX() / Level.TILE))) seal(g, x0 + po.getCenterX() / Level.TILE * tw, y0 + po.getCenterY() / Level.TILE * th, w.isPortalOpen(), tick);
        int alive = 0;
        for (Enemy e : w.getEnemies()) {
            if (!e.isAlive()) continue;
            alive++;
            if (!known(seen, (int) (e.getCenterX() / Level.TILE))) continue;
            double mx = x0 + e.getCenterX() / Level.TILE * tw, my = y0 + e.getCenterY() / Level.TILE * th;
            if (e.isBoss()) skull(g, mx, my, 1.0);
            else { rect(g, new Color(50, 6, 6), mx - 1.7, my - 1.7, 3.4, 3.4); rect(g, new Color(206, 44, 44), mx - 1.1, my - 1.1, 2.2, 2.2); }
        }
        double bl = 0.5 + 0.5 * Math.sin(tick * 0.16), d = p.isFacingRight() ? 1 : -1;                                // Bokbok: a blinking gold arrow
        double mx = x0 + p.getCenterX() / Level.TILE * tw, my = y0 + p.getCenterY() / Level.TILE * th;
        Path2D.Double arrow = new Path2D.Double(); arrow.moveTo(mx + d * 4.6, my); arrow.lineTo(mx - d * 2.6, my - 3.4); arrow.lineTo(mx - d * 1.3, my); arrow.lineTo(mx - d * 2.6, my + 3.4); arrow.closePath();
        g.setColor(new Color(40, 24, 8)); g.setStroke(new BasicStroke(1.7f)); g.draw(arrow); g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(255, (int) (190 + 50 * bl), (int) (60 + 90 * bl))); g.fill(arrow);

        // ---- legend and numbers, written in ink
        double ly = 124;
        MenuFont.draw(g, "PALATANDAAN", 26, ly, 0.7, new Color(110, 24, 30), 1.2);
        rect(g, new Color(110, 24, 30, 140), 26, ly + 6.4, 56, 0.5);
        String[] labels = { "BOKBOK", "PORTAL", "DWENDE", "NILALANG", "BOSS" };
        double lx = 26; ly += 11;
        for (int i = 0; i < labels.length; i++) {
            if (i == 0) { Path2D.Double a2 = new Path2D.Double(); a2.moveTo(lx + 4, ly + 2); a2.lineTo(lx, ly - 1); a2.lineTo(lx + 1, ly + 2); a2.lineTo(lx, ly + 5); a2.closePath(); g.setColor(new Color(40, 24, 8)); g.setStroke(new BasicStroke(1.2f)); g.draw(a2); g.setStroke(new BasicStroke(1f)); g.setColor(new Color(255, 214, 80)); g.fill(a2); }
            else if (i == 1) seal(g, lx + 2, ly + 2, true, 0);
            else if (i == 2) mushroom(g, lx + 2, ly + 2.5, false);
            else if (i == 3) { rect(g, new Color(50, 6, 6), lx - 0.2, ly + 0.3, 3.8, 3.8); rect(g, new Color(206, 44, 44), lx + 0.4, ly + 0.9, 2.6, 2.6); }
            else skull(g, lx + 2.2, ly + 2, 0.8);
            MenuFont.draw(g, labels[i], lx + 9, ly, 0.6, INK, 1.1);
            lx += 13 + MenuFont.width(labels[i], 0.6, 1.1) + 7;
        }
        String stats = "NILALANG NA NATIRA " + alive + "    NAGALUGAD " + (seen.length == 0 ? 0 : 100 * seenCount / seen.length) + " PORSYENTO";
        MenuFont.draw(g, stats, 26, ly + 12, 0.6, INK, 1.2);
        MenuFont.draw(g, w.isPortalOpen() ? "BUKAS ANG PORTAL" : "SARADO ANG PORTAL", 26, ly + 20.5, 0.6, w.isPortalOpen() ? new Color(90, 40, 150) : new Color(110, 24, 30), 1.2);
        MenuFont.drawCentered(g, "M O ESC  ISARA ANG MAPA", VIEW_W / 2.0 - 14, VIEW_H - 21, 0.62, new Color(110, 24, 30), new Color(176, 146, 104, 120), 1.3);
    }

    private static boolean known(boolean[] seen, int col) { return col >= 0 && col < seen.length && seen[col]; }

    /** The portal as a wax seal: a round blob with a ring, purple when open, cold grey when sealed. */
    private static void seal(Graphics2D g, double cx, double cy, boolean open, long tick) {
        double pulse = 0.6 + 0.4 * Math.sin(tick * 0.12);
        Color wax = open ? new Color(120, 50, 190) : new Color(96, 84, 110);
        if (open) { g.setColor(new Color(170, 100, 240, (int) (60 + 70 * pulse))); g.fill(new Ellipse2D.Double(cx - 6, cy - 7.5, 12, 15)); }
        g.setColor(new Color(30, 14, 40)); g.fill(new Ellipse2D.Double(cx - 3.9, cy - 4.9, 7.8, 9.8));
        g.setColor(wax); g.fill(new Ellipse2D.Double(cx - 3.2, cy - 4.2, 6.4, 8.4));
        g.setColor(open ? new Color(220, 190, 255) : new Color(170, 160, 180)); g.setStroke(new BasicStroke(0.6f)); g.draw(new Ellipse2D.Double(cx - 2, cy - 3, 4, 6)); g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(255, 255, 255, 110)); g.fill(new Ellipse2D.Double(cx - 2.4, cy - 3.6, 1.6, 2.2));
    }

    /** The dwende, as a tiny mushroom (a check mark inside when his gift has been taken). */
    private static void mushroom(Graphics2D g, double cx, double cy, boolean done) {
        rect(g, new Color(30, 20, 14), cx - 1.8, cy - 0.5, 3.6, 4.3);
        rect(g, new Color(236, 218, 180), cx - 1.1, cy, 2.2, 3.2);
        Path2D.Double cap = new Path2D.Double(); cap.moveTo(cx - 4.6, cy); cap.curveTo(cx - 4.6, cy - 5.6, cx + 4.6, cy - 5.6, cx + 4.6, cy); cap.closePath();
        g.setColor(new Color(40, 12, 12)); g.setStroke(new BasicStroke(1.5f)); g.draw(cap); g.setStroke(new BasicStroke(1f));
        g.setColor(done ? new Color(70, 140, 80) : new Color(200, 40, 40)); g.fill(cap);
        rect(g, new Color(255, 244, 220), cx - 2.4, cy - 3, 1.1, 1.1); rect(g, new Color(255, 244, 220), cx + 0.8, cy - 3.4, 1.3, 1.3); rect(g, new Color(255, 244, 220), cx + 2.4, cy - 1.6, 0.9, 0.9);
        if (done) MenuFont.draw(g, "OK", cx - 2.4, cy - 11, 0.6, new Color(30, 100, 40), 1);
        else MenuFont.draw(g, "?", cx - 1.2, cy - 11, 0.8, new Color(110, 24, 30), 1);
    }

    /** The boss: a little skull with burning eyes. */
    private static void skull(Graphics2D g, double cx, double cy, double s) {
        rect(g, new Color(40, 10, 10), cx - 3.8 * s, cy - 3.6 * s, 7.6 * s, 7.2 * s);
        rect(g, new Color(238, 228, 202), cx - 3 * s, cy - 2.8 * s, 6 * s, 4.6 * s); rect(g, new Color(238, 228, 202), cx - 2 * s, cy + 1.2 * s, 4 * s, 2 * s);
        rect(g, new Color(210, 30, 30), cx - 2.1 * s, cy - 1.5 * s, 1.5 * s, 1.5 * s); rect(g, new Color(210, 30, 30), cx + 0.6 * s, cy - 1.5 * s, 1.5 * s, 1.5 * s);
        rect(g, new Color(40, 10, 10), cx - 0.4 * s, cy + 0.2 * s, 0.8 * s, 1 * s);
    }
}

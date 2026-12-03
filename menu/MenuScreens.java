package sugilanon.menu;

import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;

/**
 * Draws every menu screen: main menu, options, credits, character choice and the pause menu.
 * (GamePanel decides WHEN to show them; this class only decides how they LOOK.)
 */
public final class MenuScreens {
    private static final int VIEW_W = World.VIEW_W, VIEW_H = World.VIEW_H;
    private static final double BUTTON_W = 80, BUTTON_H = 19, BUTTON_GAP = 4, LEFT = 20;

    private MenuScreens() { }

    private static void buttons(Graphics2D g, Menu m, double x, double y, double w, double h, double gap, long tick) {
        for (int i = 0; i < m.size(); i++) sugilanon.core.Pointer.menuItem(m, i, x, y + i * (h + gap), w, h);
        for (int i = 0; i < m.size(); i++) MenuStyle.button(g, x, y + i * (h + gap), w, h, m.getItem(i), i == m.getSelected(), tick);
    }

    // ------------------------------------------------------------ main menu
    public static void drawMain(Graphics2D g, Menu menu, long tick) { drawMain(g, menu, tick, true, "", 0, 0); }

    private static double[] SELAMT = new double[8];

    /**
     * The main menu: small, quiet words centred in the middle of the screen. The chosen word eases from dim blue to bright white,
     * its letters drift slightly apart and a soft light gathers behind it. Thin dark-red lines frame the list.
     * canLoad = there is a saved game (LOAD GAME is dim otherwise), saveInfo = a line about the save, found / total = pages of Libro ni Lola.
     */
    public static void drawMain(Graphics2D g, Menu menu, long tick, boolean canLoad, String saveInfo, int found, int total) {
        TitleArt art = TitleArt.get();
        if (art != null) {                                                    // the title picture with the woodland buttons
            int sel = menu.getSelected();
            String info = sel == 1 ? (canLoad && !saveInfo.isEmpty() ? saveInfo : !canLoad ? "No saved game yet" : "") : sel == 2 ? "Discovered " + found + " of " + total : "";
            art.drawMain(g, menu, tick, canLoad ? -1 : 1, info);
            return;
        }
        MenuBackground.draw(g, tick);
        final double cx = VIEW_W / 2.0, step = 8.7, y0 = (VIEW_H - 7) / 2.0 - 5 * step / 2 - 0.5, ps = 0.75, spacing = 2.3;
        int n = menu.size();
        if (SELAMT.length < n) SELAMT = new double[n];
        double yTop = y0 - 7, yBot = y0 + (n - 1) * step + 10;
        MenuFx.glow(g, cx, y0 + (n - 1) * step / 2 + 2, 100, 40, new Color(1, 4, 9), 255);                    // a soft dark pool behind the words, like the dark floor of the cave
        g.setColor(new Color(150, 30, 42, 120));
        g.fill(new Rectangle2D.Double(cx - 34, yTop, 68, 0.6));
        g.setColor(new Color(150, 30, 42, 80));
        g.fill(new Rectangle2D.Double(cx - 24, yBot, 48, 0.6));
        for (int i = 0; i < n; i++) {
            boolean sel = i == menu.getSelected(), enabled = i != 1 || canLoad;
            SELAMT[i] += ((sel ? 1.0 : 0.0) - SELAMT[i]) * 0.1;                                       // every frame a little closer to the new state: smooth at any frame rate
            double e = SELAMT[i] * SELAMT[i] * (3 - 2 * SELAMT[i]);
            String label = menu.getItem(i);
            double sp = spacing + 0.5 * e, w = MenuFont.width(label, ps, sp), x = Math.round((cx - w / 2) * 4) / 4.0, y = Math.round((y0 + i * step) * 4) / 4.0;
            Color dim = enabled ? new Color(132, 166, 200) : new Color(66, 82, 100), bright = new Color(244, 250, 255);
            Color col = enabled ? new Color((int) (dim.getRed() + (bright.getRed() - dim.getRed()) * e), (int) (dim.getGreen() + (bright.getGreen() - dim.getGreen()) * e),
                    (int) (dim.getBlue() + (bright.getBlue() - dim.getBlue()) * e)) : dim;
            if (e > 0.02 && enabled) MenuFx.glow(g, cx, y + 2.2, w * 0.62 + 12, 7, new Color(150, 190, 235), (int) (34 * e));
            MenuFont.draw(g, label, x + 0.75, y + 0.75, ps, new Color(1, 4, 9, 230), sp);
            MenuFont.draw(g, label, x, y, ps, col, sp);
        }
        int sel = menu.getSelected();
        String info = null;
        Color infoColor = new Color(214, 190, 130);
        if (sel == 1) { info = canLoad && !saveInfo.isEmpty() ? saveInfo : "NO SAVED GAME YET"; if (!canLoad) infoColor = new Color(110, 130, 150); }
        else if (sel == 2) info = "DISCOVERED " + found + " OF " + total;
        if (info != null) MenuFont.draw(g, info, Math.round((cx - MenuFont.width(info, 0.5, 2.0) / 2) * 4) / 4.0, yTop - 8, 0.5, infoColor, 2.0);
        String foot = "SUGILANON  -  MYTHICAL FILIPINO CREATURES  -  " + GameConfig.VERSION_LABEL;
        MenuFont.draw(g, foot, Math.round((cx - MenuFont.width(foot, 0.5, 1.8) / 2) * 4) / 4.0, VIEW_H - 7, 0.5, new Color(92, 122, 152), 1.8);
    }

    // ------------------------------------------------------------ options
    /** Rows of the options: 0 sound (switch), 1 music (slider), 2 effects (slider), 3 screen shake (switch), 4 lighting (switch), 5 controls, 6 back. */
    public static final String[] OPTION_ROWS = { "SOUND", "MUSIC VOLUME", "EFFECTS VOLUME", "SCREEN SHAKE", "LIGHTING", "CONTROLS", "BACK" };

    private static void optionsHeading(Graphics2D g, String text, double y) {
        MenuFont.drawCentered(g, text, VIEW_W / 2.0, y, 1.9, MenuStyle.TEXT, MenuStyle.TEXT_SHADOW, 2.2);
        double w = MenuFont.width(text, 1.9, 2.2) * 0.9, cx = VIEW_W / 2.0, ly = y + MenuFont.GLYPH_H * 1.9 + 3;
        g.setColor(new Color(176, 130, 66, 200)); g.fill(new Rectangle2D.Double(cx - w / 2, ly, w, 0.6));
        UiKit.batek(g, cx - w * 0.3, ly + 1.4, w * 0.6, 1.8, new Color(170, 24, 36, 210));
    }

    /** A pill switch: gold with the knob on the right when on, dark with the knob on the left when off. */
    private static void pill(Graphics2D g, double x, double y, boolean on, double e) {
        g.setColor(new Color(0, 0, 0, 120)); g.fill(new Rectangle2D.Double(x - 0.5, y - 0.5, 25, 8));
        g.setColor(on ? new Color(214, 156, 56) : new Color(58, 50, 58)); g.fill(new Rectangle2D.Double(x, y, 24, 7));
        g.setColor(on ? new Color(255, 214, 120) : new Color(86, 76, 86)); g.fill(new Rectangle2D.Double(x, y, 24, 1));
        double kx = on ? x + 16.5 : x + 0.8;
        g.setColor(new Color(30, 18, 10)); g.fill(new Rectangle2D.Double(kx - 0.4, y + 0.4 - 0.4, 7.4, 6.8));
        g.setColor(on ? new Color(255, 244, 214) : new Color(190, 180, 190)); g.fill(new Rectangle2D.Double(kx, y + 0.4, 6.6, 6));
        MenuFont.draw(g, on ? "ON" : "OFF", x - 3 - MenuFont.width(on ? "ON" : "OFF", 0.62, 1.2), y + 0.8, 0.62, on ? new Color(255, 214, 120) : new Color(150, 140, 156), 1.2);
    }

    /** A slider: a carved groove with a gold fill, a diamond knob and the percentage. */
    private static void slider(Graphics2D g, double x, double y, double w, double value, double e) {
        g.setColor(new Color(0, 0, 0, 130)); g.fill(new Rectangle2D.Double(x - 0.6, y + 2.1, w + 1.2, 3.8));
        g.setColor(new Color(58, 50, 58)); g.fill(new Rectangle2D.Double(x, y + 2.7, w, 2.6));
        g.setColor(mixCol(new Color(200, 140, 48), new Color(255, 214, 120), e)); g.fill(new Rectangle2D.Double(x, y + 2.7, w * value, 2.6));
        g.setColor(new Color(255, 236, 190, 150)); g.fill(new Rectangle2D.Double(x, y + 2.7, w * value, 0.7));
        for (int i = 1; i < 10; i++) { g.setColor(new Color(0, 0, 0, 70)); g.fill(new Rectangle2D.Double(x + w * i / 10.0 - 0.15, y + 2.7, 0.3, 2.6)); }
        double kx = x + w * value;
        java.awt.geom.Path2D.Double d = new java.awt.geom.Path2D.Double(); d.moveTo(kx, y + 0.2); d.lineTo(kx + 2.6, y + 4); d.lineTo(kx, y + 7.8); d.lineTo(kx - 2.6, y + 4); d.closePath();
        g.setColor(new Color(30, 18, 10)); g.setStroke(new java.awt.BasicStroke(1.5f)); g.draw(d); g.setStroke(new java.awt.BasicStroke(1f));
        g.setColor(new Color(255, 232, 160)); g.fill(d);
        String pct = Math.round(value * 100) + "";
        MenuFont.draw(g, pct, x + w + 5, y + 1.2, 0.62, new Color(255, 214, 120), 1.2);
    }

    private static Color mixCol(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t), (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    public static void drawOptions(Graphics2D g, Menu menu, long tick, boolean showControls) {
        MenuBackground.draw(g, tick);
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new Rectangle2D.Double(0, 0, VIEW_W, VIEW_H));
        if (showControls) { drawControls(g, tick); return; }
        optionsHeading(g, "OPTIONS", 7);
        double x = 52, w = 216, h = 15.5, gap = 3.0, y0 = 32, trackX = x + w - 96, trackW = 70;
        for (int i = 0; i < OPTION_ROWS.length; i++) {
            double y = y0 + i * (h + gap);
            boolean sel = i == menu.getSelected();
            sugilanon.core.Pointer.menuItem(menu, i, x, y, w, h);
            if (i == 1 || i == 2) {
                final int row = i;
                sugilanon.core.Pointer.slider(trackX - 3, y, trackW + 6, h, () -> { if (menu.getSelected() != row) { menu.setSelected(row); sugilanon.audio.GameAudio.play(sugilanon.audio.Cue.UI_MOVE); } },
                        ux -> { menu.setSelected(row); double v = Math.round(Math.max(0, Math.min(1, (ux - trackX) / trackW)) * 20) / 20.0; if (row == 1) GameSettings.setMusicVolume(v); else GameSettings.setSfxVolume(v); sugilanon.audio.GameAudio.applyVolumes(); });
            }
        }
        for (int i = 0; i < OPTION_ROWS.length; i++) {
            double y = y0 + i * (h + gap);
            boolean sel = i == menu.getSelected();
            double e = MenuStyle.plate(g, x, y, w, h, OPTION_ROWS[i], sel, tick, true), body = h - 2.0;
            Color label = mixCol(new Color(238, 236, 252), new Color(255, 214, 120), e);
            double ty = y + (body - MenuFont.GLYPH_H * 0.85) / 2 + 0.2;
            boolean action = i >= 5;
            if (action) MenuFont.drawCentered(g, OPTION_ROWS[i], x + w / 2, ty, 0.85, label, MenuStyle.TEXT_SHADOW, 2.0);
            else MenuFont.draw(g, OPTION_ROWS[i], x + 9, ty, 0.85, label, 2.0);
            double cy = y + (body - 7.6) / 2;
            if (i == 0) pill(g, x + w - 34, cy + 0.3, GameSettings.isSoundOn(), e);
            else if (i == 1) slider(g, trackX, cy, trackW, GameSettings.getMusicVolume(), e);
            else if (i == 2) slider(g, trackX, cy, trackW, GameSettings.getSfxVolume(), e);
            else if (i == 3) pill(g, x + w - 34, cy + 0.3, GameSettings.isShakeOn(), e);
            else if (i == 4) pill(g, x + w - 34, cy + 0.3, GameSettings.isLightingOn(), e);
        }
        MenuFont.drawCentered(g, "UP DOWN CHOOSE    LEFT RIGHT CHANGE    ESC BACK", VIEW_W / 2.0, VIEW_H - 10, 0.55, new Color(190, 180, 170), MenuStyle.TEXT_SHADOW, 1.3);
    }

    /** One key on a bronze cap: a dark top with a bright lip and a darker edge below. */
    private static void cap(Graphics2D g, double x, double y, double w, double h, String label) {
        g.setColor(new Color(0, 0, 0, 160)); g.fill(new Rectangle2D.Double(x - 0.6, y - 0.6, w + 1.2, h + 1.8));
        g.setColor(new Color(176, 130, 66)); g.fill(new Rectangle2D.Double(x, y, w, h));
        g.setColor(new Color(255, 232, 160)); g.fill(new Rectangle2D.Double(x, y, w, 0.7));
        g.setColor(new Color(60, 42, 34)); g.fill(new Rectangle2D.Double(x + 0.7, y + 0.7, w - 1.4, h - 2.2));
        g.setColor(new Color(110, 78, 40)); g.fill(new Rectangle2D.Double(x, y + h - 1.0, w, 1.0));
        MenuFont.draw(g, label, x + 2.5, y + 1.3, 0.62, new Color(255, 214, 120), 1.0);
    }

    /** The list of controls: two columns, each key on its own little bronze cap. */
    public static void drawControls(Graphics2D g, long tick) {
        UiKit.frame(g, 22, 6, VIEW_W - 44, 146, false);
        for (double k = 0; k < 140; k += 1) { g.setColor(new Color(10, 6, 8, 205 - (int) (35 * k / 140))); g.fill(new Rectangle2D.Double(25, 9 + k, VIEW_W - 50, 1.05)); }
        MenuFont.drawCentered(g, "CONTROLS", VIEW_W / 2.0, 12, 1.5, new Color(255, 214, 120), MenuStyle.TEXT_SHADOW, 1.8);
        g.setColor(new Color(176, 130, 66, 190)); g.fill(new Rectangle2D.Double(VIEW_W / 2.0 - 40, 25.5, 80, 0.6));
        String[][][] cols = {
            { { "MOVE", "A", "D" }, { "JUMP", "W", "SPACE" }, { "DASH", "SHIFT" }, { "ATTACK", "J" }, { "SLASH WAVE", "U" }, { "TALK TO DWENDE", "E" }, { "OPEN THE MAP", "M" } },
            { { "HOLY WATER", "1" }, { "BAWANG (GARLIC)", "2" }, { "HOLY BURST", "3" }, { "BLADE SLAM", "4" }, { "HP POTION", "Z" }, { "MANA POTION", "X" }, { "PAUSE", "ESC" } }
        };
        for (int c = 0; c < 2; c++) {
            double cx = c == 0 ? 36 : 166;
            for (int r = 0; r < cols[c].length; r++) {
                double y = 34 + r * 13.6;
                String[] row = cols[c][r];
                MenuFont.draw(g, row[0], cx, y + 0.6, 0.72, new Color(238, 236, 252), 1.4);
                double kx = cx + 118;
                for (int k = row.length - 1; k >= 1; k--) {
                    double kw = MenuFont.width(row[k], 0.62, 1.0) + 5;
                    kx -= kw + 1.6;
                    cap(g, kx, y - 1.4, kw, 9, row[k]);
                }
                g.setColor(new Color(176, 130, 66, 40)); g.fill(new Rectangle2D.Double(cx, y + 9.4, 128, 0.4));
            }
        }
        MenuFont.drawCentered(g, "MOUSE   LEFT CLICK ATTACKS   RIGHT CLICK SLASH WAVE   MIDDLE CLICK HOLY BURST", VIEW_W / 2.0, 133.5, 0.52, new Color(214, 190, 130), MenuStyle.TEXT_SHADOW, 1.3);
        sugilanon.core.Pointer.key((VIEW_W - 80) / 2.0, 154, 80, BUTTON_H - 4, java.awt.event.KeyEvent.VK_ENTER);
        MenuStyle.button(g, (VIEW_W - 80) / 2.0, 154, 80, BUTTON_H - 4, "BACK", true, tick);
    }

    // ------------------------------------------------------------ credits
    private static java.awt.image.BufferedImage creditLogo, creditKairo;
    private static long creditsLast = -100;
    private static int creditsAge;
    private static long creditsStart;

    private static void fadeText(Graphics2D g, java.awt.Composite keep, double a) {
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, a))));
    }

    /**
     * The credits: the golden SUGILANON logo, the roles in gold and the names in white with carved dividers, then the KAIRO logo and the thank-you.
     * Every part fades in a little after the one before it (one age counter), sparks drift up through the dark, and the plate is the bronze-and-glass of the menus.
     */
    public static void drawCredits(Graphics2D g, Menu back, long tick) {
        if (tick - creditsLast > 90 || tick < creditsLast) creditsStart = tick;       // a new visit starts the fade-in again (a short hitch in the frame rate does not)
        creditsLast = tick; creditsAge = (int) (tick - creditsStart) + 1;
        MenuBackground.draw(g, tick);
        g.setColor(new Color(0, 0, 0, 120));
        g.fill(new Rectangle2D.Double(0, 0, VIEW_W, VIEW_H));
        if (creditLogo == null) { creditLogo = LogoSplash.load("sugilanon_logo.png", 0.31, false); creditKairo = LogoSplash.load("kairo_logo.png", 0.13, true); }
        final double cx = VIEW_W / 2.0, px = 56, py = 4, pw = VIEW_W - 112, ph = 148;
        java.awt.Composite keep = g.getComposite();
        // the plate: smoked glass in a woven frame, with a soft golden light behind the logo
        UiKit.frame(g, px, py, pw, ph, false);
        for (double k = 0; k < ph - 6; k += 1) { g.setColor(new Color(10, 6, 8, (int) (205 - 40 * k / ph))); g.fill(new Rectangle2D.Double(px + 3, py + 3 + k, pw - 6, 1.05)); }
        g.setPaint(new java.awt.RadialGradientPaint((float) cx, 26f, 62f, new float[] { 0f, 1f }, new Color[] { new Color(230, 150, 60, 52), new Color(230, 150, 60, 0) }));
        g.fill(new Rectangle2D.Double(px + 3, py + 3, pw - 6, 100));
        g.setPaint(null);
        // the logo and the subtitle
        double a0 = Math.min(1, creditsAge / 24.0);
        fadeText(g, keep, a0);
        if (creditLogo != null) {
            double lw = creditLogo.getWidth() / 4.0, lh = creditLogo.getHeight() / 4.0;
            Object oi = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(creditLogo, (int) Math.round(cx - lw / 2), 6, (int) Math.round(lw), (int) Math.round(lh), null);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oi != null ? oi : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        } else MenuFont.drawCentered(g, "SUGILANON", cx, 14, 2.0, MenuStyle.BLOOD, MenuStyle.TEXT_SHADOW, 1.5);
        String[] lines = GameConfig.CREDITS;
        java.util.List<String[]> pairs = new java.util.ArrayList<>();
        String subtitle = lines.length > 1 ? lines[1] : "", thanks = lines[lines.length - 1];
        for (int i = 3; i + 1 < lines.length - 1; i += 3) pairs.add(new String[] { lines[i], lines[i + 1] });
        MenuFont.drawCentered(g, subtitle, cx, 42.5, 0.6, new Color(214, 204, 186), MenuStyle.TEXT_SHADOW, 1.7);
        g.setComposite(keep);
        // divider with diamond
        divider(g, cx, 50.5, 70 * Math.min(1, Math.max(0, (creditsAge - 14) / 24.0)));
        // the credits, one after the other
        double y = 55;
        int team = -1;
        for (int i = 0; i < pairs.size(); i++) if (pairs.get(i)[0].toUpperCase().contains("TEAM")) team = i;
        int shown = 0;
        for (int i = 0; i < pairs.size(); i++) {
            if (i == team) continue;
            double a = Math.min(1, Math.max(0, (creditsAge - (30 + shown * 16)) / 18.0)), rise = (1 - a) * 3;
            fadeText(g, keep, a);
            MenuFont.drawCentered(g, pairs.get(i)[0], cx, y + rise, 0.6, new Color(236, 186, 92), MenuStyle.TEXT_SHADOW, 2.2);
            MenuFont.drawCentered(g, pairs.get(i)[1], cx, y + 7.2 + rise, 0.95, new Color(244, 240, 252), MenuStyle.TEXT_SHADOW, 1.6);
            g.setComposite(keep);
            y += 17.5;
            shown++;
        }
        divider(g, cx, y - 1.5, 70 * Math.min(1, Math.max(0, (creditsAge - 30 - shown * 16) / 24.0)));
        // the team: its logo, and what it was made with
        double at = Math.min(1, Math.max(0, (creditsAge - (36 + shown * 16)) / 22.0));
        fadeText(g, keep, at);
        if (creditKairo != null) {
            double kw = creditKairo.getWidth() / 4.0, kh = creditKairo.getHeight() / 4.0;
            Object oi = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(creditKairo, (int) Math.round(cx - kw / 2), (int) Math.round(y + 1), (int) Math.round(kw), (int) Math.round(kh), null);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oi != null ? oi : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            y += kh + 2;
        } else if (team >= 0) { MenuFont.drawCentered(g, pairs.get(team)[0], cx, y + 1, 0.6, new Color(236, 186, 92), MenuStyle.TEXT_SHADOW, 2.2); y += 9; }
        if (team >= 0) MenuFont.drawCentered(g, pairs.get(team)[1], cx, y, 0.62, new Color(214, 204, 186), MenuStyle.TEXT_SHADOW, 1.5);
        g.setComposite(keep);
        double pulse = 0.78 + 0.22 * Math.sin(tick * 0.08), ath = Math.min(1, Math.max(0, (creditsAge - (50 + shown * 16)) / 22.0));
        fadeText(g, keep, ath * pulse);
        MenuFont.drawCentered(g, thanks, cx, y + 9, 0.7, new Color(255, 214, 120), MenuStyle.TEXT_SHADOW, 1.6);
        g.setComposite(keep);
        // sparks drifting up through the plate
        for (int i = 0; i < 18; i++) {
            double sx = px + 6 + ((i * 53 + 11) % (int) (pw - 12)) + Math.sin(tick * 0.03 + i) * 3, sy = py + ph - ((tick * (0.14 + (i % 4) * 0.05) + i * 29) % (ph - 6));
            double tw = 0.5 + 0.5 * Math.sin(tick * 0.1 + i * 1.7);
            g.setColor(new Color(255, 200, 110, (int) (150 * tw)));
            g.fill(new Rectangle2D.Double(sx, sy, 1, 1));
        }
        sugilanon.core.Pointer.key((VIEW_W - 80) / 2.0, 157, 80, BUTTON_H, java.awt.event.KeyEvent.VK_ENTER);
        MenuStyle.button(g, (VIEW_W - 80) / 2.0, 157, 80, BUTTON_H, back.getItem(0), true, tick);
    }

    /** A thin gold line that grows from the middle, with a small diamond. */
    private static void divider(Graphics2D g, double cx, double y, double half) {
        if (half < 1) return;
        g.setColor(new Color(176, 130, 66, 190)); g.fill(new Rectangle2D.Double(cx - half, y, half * 2, 0.6));
        g.setColor(new Color(120, 82, 40, 150)); g.fill(new Rectangle2D.Double(cx - half * 0.8, y + 1.0, half * 1.6, 0.4));
        java.awt.geom.Path2D.Double d = new java.awt.geom.Path2D.Double(); d.moveTo(cx, y - 2); d.lineTo(cx + 2, y + 0.3); d.lineTo(cx, y + 2.6); d.lineTo(cx - 2, y + 0.3); d.closePath();
        g.setColor(new Color(40, 24, 10)); g.fill(new java.awt.geom.Path2D.Double(d.getBounds2D().createIntersection(d.getBounds2D())));
        g.setColor(new Color(236, 186, 92)); g.fill(d);
    }

    // ------------------------------------------------------------ choose your hero
    public static void drawCharacter(Graphics2D g, long tick) {
        MenuBackground.draw(g, tick);
        g.setColor(new Color(0, 0, 0, 175));
        g.fill(new Rectangle2D.Double(0, 0, VIEW_W, VIEW_H));
        optionsHeading(g, "CHOOSE YOUR HERO", 4);
        Gender[] options = Gender.values();
        String[][] about = { { "BOKBOK", "BRAVE AND QUICK TO LAUGH", "HE CARRIES A BOLO AND A BIG HEART" }, { "APOL", "FEARLESS AND SHARP EYED", "SHE CARRIES A BOLO AND A BIG HEART" } };
        double cw = 108, ch = 106, cy = 28;
        for (int i = 0; i < options.length; i++) {
            boolean sel = GameSettings.getGender() == options[i];
            double cx = 160 + (i == 0 ? -1 : 1) * 62, px = cx - cw / 2;
            final int ci = i;
            sugilanon.core.Pointer.hot(px, cy, cw, ch, () -> { if (GameSettings.getGender() != options[ci]) { GameSettings.setGender(options[ci]); sugilanon.audio.GameAudio.play(sugilanon.audio.Cue.UI_MOVE); } }, () -> GameSettings.setGender(options[ci]));
            double e = MenuStyle.plate(g, px, cy, cw, ch, "hero" + i, sel, tick, true);
            // a spotlight on the floor and a soft light behind the hero
            double footY = cy + 72;
            g.setPaint(new java.awt.RadialGradientPaint((float) cx, (float) (footY - 24), 46f, new float[] { 0f, 1f },
                    new Color[] { new Color(255, 190, 90, (int) (30 + 80 * e)), new Color(255, 190, 90, 0) }));
            g.fill(new Rectangle2D.Double(px + 2, cy + 2, cw - 4, ch - 4)); g.setPaint(null);
            g.setColor(new Color(0, 0, 0, (int) (90 + 30 * e))); g.fill(new java.awt.geom.Ellipse2D.Double(cx - 17, footY - 2.4, 34, 5.6));
            g.setColor(new Color(255, 200, 110, (int) (40 * e))); g.setStroke(new java.awt.BasicStroke(0.6f)); g.draw(new java.awt.geom.Ellipse2D.Double(cx - 19, footY - 3.4, 38, 7.6)); g.setStroke(new java.awt.BasicStroke(1f));
            // the hero: walking and bobbing when chosen, standing quietly in the dark when not
            Sprite hero = SpriteBank.player(options[i], 0);
            HeroSheet sh = SpriteBank.heroSheet(options[i]);
            int walk = sh != null ? sh.getWalk() : 2, idle = sh != null ? sh.getIdle() : 0;
            double sc = 3.3, bob = sel ? -Math.abs(Math.sin(tick * 0.12)) * 1.8 : 0, top = footY - 58 / 64.0 * 16 * sc + bob;
            Object oi = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int frame = sel ? walk + (int) ((tick / 6) % 4) : idle + (int) ((tick / 14) % 2);
            hero.draw(g, cx - 8 * sc, top, frame, true, false, sc);
            if (!sel) {
                java.awt.Composite keep = g.getComposite();
                g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.5f));
                hero.silhouette(0x05060C).draw(g, cx - 8 * sc, top, frame, true, false, sc);
                g.setComposite(keep);
            }
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oi != null ? oi : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            // name, a gold line, and two lines about the hero
            Color nameCol = mixCol(new Color(170, 160, 190), new Color(255, 214, 120), e);
            MenuFont.drawCentered(g, about[i][0], cx, cy + 75, 1.3, nameCol, MenuStyle.TEXT_SHADOW, 2.0);
            g.setColor(new Color(176, 130, 66, (int) (90 + 110 * e))); g.fill(new Rectangle2D.Double(cx - 30, cy + 86, 60, 0.5));
            MenuFont.drawCentered(g, about[i][1], cx, cy + 89, 0.5, mixCol(new Color(130, 124, 140), new Color(238, 232, 220), e), MenuStyle.TEXT_SHADOW, 1.2);
            MenuFont.drawCentered(g, about[i][2], cx, cy + 95.5, 0.45, mixCol(new Color(100, 96, 110), new Color(190, 176, 150), e), MenuStyle.TEXT_SHADOW, 1.1);
            if (sel) {                                                                                                  // the "chosen" tab and sparks
                String tag = "CHOSEN";
                double tw = MenuFont.width(tag, 0.6, 1.6) + 12, tx = cx - tw / 2, ty = cy - 5;
                g.setColor(new Color(8, 5, 6)); g.fill(new Rectangle2D.Double(tx - 0.7, ty - 0.7, tw + 1.4, 9.4));
                g.setColor(new Color(176, 130, 66)); g.fill(new Rectangle2D.Double(tx, ty, tw, 8)); g.setColor(new Color(255, 232, 160)); g.fill(new Rectangle2D.Double(tx, ty, tw, 0.6));
                g.setColor(new Color(60, 30, 8)); g.fill(new Rectangle2D.Double(tx + 0.7, ty + 0.7, tw - 1.4, 6.6));
                MenuFont.draw(g, tag, tx + 6, ty + 1.6, 0.6, new Color(255, 214, 120), 1.6);
                for (int k = 0; k < 9; k++) {
                    double sx = px + 6 + ((k * 37 + 11) % (int) (cw - 12)), sy = cy + ch - 4 - ((tick * (0.2 + (k % 3) * 0.06) + k * 23) % (ch - 8)), tw2 = 0.5 + 0.5 * Math.sin(tick * 0.12 + k * 1.9);
                    g.setColor(new Color(255, 214, 130, (int) (170 * tw2))); g.fill(new Rectangle2D.Double(sx, sy, 1, 1));
                }
            }
        }
        MenuFont.drawCentered(g, "LEFT RIGHT CHOOSE    ENTER BEGIN    ESC BACK", VIEW_W / 2.0, 142.5, 0.55, new Color(190, 180, 170), MenuStyle.TEXT_SHADOW, 1.3);
        sugilanon.core.Pointer.key((VIEW_W - 84) / 2.0, 154, 84, 18, java.awt.event.KeyEvent.VK_ENTER);
        MenuStyle.button(g, (VIEW_W - 84) / 2.0, 154, 84, 18, "START", true, tick);
    }

    // ------------------------------------------------------------ pause
    private static void miniBar(Graphics2D g, double x, double y, double w, double h, double frac, Color dark, Color mid, Color light) {
        g.setColor(new Color(0, 0, 0, 150)); g.fill(new Rectangle2D.Double(x - 0.7, y - 0.7, w + 1.4, h + 1.4));
        g.setColor(dark); g.fill(new Rectangle2D.Double(x, y, w, h));
        double fw = w * Math.max(0, Math.min(1, frac));
        g.setColor(mid); g.fill(new Rectangle2D.Double(x, y, fw, h));
        g.setColor(light); g.fill(new Rectangle2D.Double(x, y, fw, Math.max(0.5, h * 0.35)));
        g.setColor(new Color(176, 130, 66, 200)); g.fill(new Rectangle2D.Double(x - 0.7, y - 0.7, w + 1.4, 0.4)); g.fill(new Rectangle2D.Double(x - 0.7, y + h + 0.3, w + 1.4, 0.4));
    }

    public static void drawPause(Graphics2D g, Menu menu, boolean showControls, long tick, sugilanon.world.World world) {
        double dr = UiKit.dread();
        g.setColor(new Color((int) (28 * (1 - dr)), (int) (16 * (1 - dr)), (int) (8 * (1 - dr)), (int) (150 + 70 * dr)));
        g.fill(new Rectangle2D.Double(0, 0, VIEW_W, VIEW_H));
        UiKit.bloodEdges(g, VIEW_W, VIEW_H, 0.75 * dr * dr, tick, false);
        if (showControls) { drawControls(g, tick); return; }
        optionsHeading(g, "PAUSED", 5);
        // ---- the status card of the hero
        double cx0 = 16, cy0 = 30, cw = 128, ch = 128;
        UiKit.frame(g, cx0, cy0, cw, ch, false);
        for (double k = 0; k < ch - 6; k += 1) { g.setColor(new Color(10, 6, 8, 210 - (int) (40 * k / ch))); g.fill(new Rectangle2D.Double(cx0 + 3, cy0 + 3 + k, cw - 6, 1.05)); }
        g.setPaint(new java.awt.RadialGradientPaint((float) (cx0 + 28), (float) (cy0 + 24), 34f, new float[] { 0f, 1f }, new Color[] { new Color(230, 150, 60, 54), new Color(230, 150, 60, 0) }));
        g.fill(new Rectangle2D.Double(cx0 + 3, cy0 + 3, 60, 52)); g.setPaint(null);
        sugilanon.player.Player p = world.getPlayer();
        sugilanon.art.HeroSheet sheet = sugilanon.art.SpriteBank.heroSheet(GameSettings.getGender());
        sugilanon.art.Sprite hero = sugilanon.art.SpriteBank.player(GameSettings.getGender(), p.getOutfitTier());
        int idle = sheet != null ? sheet.getIdle() + (int) ((tick / 9) % 2) : 0;
        Object oi = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        hero.draw(g, cx0 + 6, cy0 + 4, idle, true, false, 2.4);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oi != null ? oi : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        double tx = cx0 + 50;
        MenuFont.draw(g, GameSettings.getGender().getLabel().toUpperCase(), tx, cy0 + 8, 1.0, new Color(255, 214, 120), 1.6);
        MenuFont.draw(g, "LEVEL " + p.getLevel(), tx, cy0 + 18, 0.72, new Color(238, 236, 252), 1.4);
        for (int i = 0; i < p.getMaxHealth(); i++) {                                                            // little hearts
            double hx = tx + (i % 5) * 7.2, hy = cy0 + 28 + (i / 5) * 6.6;
            boolean full = i < p.getHealth();
            g.setColor(full ? new Color(222, 44, 62) : new Color(60, 34, 44));
            String[] H = { ".##.##.", "#######", "#######", ".#####.", "..###..", "...#..." };
            for (int r = 0; r < H.length; r++) for (int c = 0; c < 7; c++) if (H[r].charAt(c) == '#') g.fill(new Rectangle2D.Double(hx + c * 0.8, hy + r * 0.8, 0.85, 0.85));
        }
        double by = cy0 + 48;
        MenuFont.draw(g, "MANA", cx0 + 8, by - 0.6, 0.52, new Color(150, 180, 255), 1.1);
        miniBar(g, cx0 + 30, by, 88, 3.2, p.getMana() / Math.max(1.0, p.getMaxMana()), new Color(14, 22, 54), new Color(56, 104, 240), new Color(130, 178, 255));
        int lo = sugilanon.core.XpTable.xpFor(p.getLevel()), hi = sugilanon.core.XpTable.xpFor(p.getLevel() + 1);
        MenuFont.draw(g, "XP", cx0 + 8, by + 7.4, 0.52, new Color(236, 214, 140), 1.1);
        miniBar(g, cx0 + 30, by + 8, 88, 2.6, hi > lo ? (p.getXp() - lo) / (double) (hi - lo) : 1, new Color(40, 32, 8), new Color(232, 188, 50), new Color(255, 226, 120));
        g.setColor(new Color(176, 130, 66, 120)); g.fill(new Rectangle2D.Double(cx0 + 8, by + 16, cw - 16, 0.5));
        double ly = by + 20;
        MenuFont.draw(g, (world.getLevelNumber() == 0 ? "TUTORIAL" : "AREA " + world.getLevelNumber()), cx0 + 8, ly, 0.62, new Color(236, 186, 92), 1.3);
        String area = world.getLevel().getName().toUpperCase();
        double aps = MenuFont.width(area, 0.62, 1.3) > cw - 16 ? 0.5 : 0.62;
        MenuFont.draw(g, area, cx0 + 8, ly + 7.4, aps, new Color(238, 236, 252), 1.3);
        int alive = 0; for (sugilanon.enemy.Enemy e : world.getEnemies()) if (e.isAlive()) alive++;
        MenuFont.draw(g, "CREATURES LEFT  " + alive, cx0 + 8, ly + 16, 0.58, new Color(214, 190, 190), 1.2);
        MenuFont.draw(g, "POTIONS  HP " + p.getHpPotions() + "   MP " + p.getManaPotions(), cx0 + 8, ly + 23, 0.58, new Color(214, 190, 190), 1.2);
        sugilanon.entity.Dwende dw = world.getDwende();
        if (dw != null) MenuFont.draw(g, dw.isSolved() ? "DWENDE GIFT TAKEN" : "DWENDE GIFT WAITING", cx0 + 8, ly + 30, 0.58, dw.isSolved() ? new Color(130, 210, 140) : new Color(255, 214, 120), 1.2);
        if (p.getCurse() != sugilanon.player.Player.Curse.NONE) MenuFont.draw(g, p.getCurse() == sugilanon.player.Player.Curse.SLOW ? "CURSED: SLOW" : "CURSED: WEAK", cx0 + 8, ly + 37, 0.58, new Color(200, 130, 255), 1.2);
        // ---- the choices
        double bx = 160, bw = 142, bh = 14.6, bgap = 2.6, by0 = 31;
        for (int i = 0; i < menu.size(); i++) sugilanon.core.Pointer.menuItem(menu, i, bx, by0 + i * (bh + bgap), bw, bh);
        for (int i = 0; i < menu.size(); i++) MenuStyle.button(g, bx, by0 + i * (bh + bgap), bw, bh, menu.getItem(i), i == menu.getSelected(), tick, 0.85, 2.0, true);
    }
}

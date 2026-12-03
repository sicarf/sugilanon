package sugilanon.menu;

import sugilanon.core.GameSettings;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import javax.imageio.ImageIO;

/**
 * THE TITLE SCREEN AND THE ENDING SCREEN of the SugilanonTitleAndEnding pack: two full-screen pictures (the moonlit balete with Bokbok,
 * and Bokbok home with Lola), the woodland buttons and the caption frame. Everything is drawn in "picture pixels" (1024 x 576) and the
 * transform scales it to the 320 x 180 game view, exactly like the pack's own example. The pictures are enlarged once to the size of
 * the game buffer, so drawing them every frame is very cheap. If the pack cannot be loaded, get() is null and the old menu look is used.
 */
public final class TitleArt {
    private static final Color GOLD = new Color(0xeed69a), INK = new Color(0x102622), CREAM = new Color(0xf0eddb);
    private static final double K = 320.0 / 1024.0;
    private static final Font SANS = new Font(Font.SANS_SERIF, Font.PLAIN, 1);
    private static TitleArt instance;
    private static boolean failed;

    private final Properties text = new Properties();
    private final BufferedImage title, ending;                 // the two pictures at the size of the game buffer (1280 x 720)
    private final BufferedImage titleApol, endingApol;         // the same with Apol instead of Bokbok (null if missing: Bokbok's are used)
    private final BufferedImage[][] panel = new BufferedImage[3][3];
    private final BufferedImage[][] button = new BufferedImage[4][3];      // [normal, hover, pressed, disabled][left, middle, right]
    private static final String[] STATES = { "normal", "hover", "pressed", "disabled" };
    private final double[] pop = new double[8];                 // eased "selected" amount of each menu button
    private Shape headingShape;

    private TitleArt() throws IOException {
        try (InputStream in = TitleArt.class.getResourceAsStream("titleending/Screens.properties")) {
            if (in == null) throw new IOException("titleending/Screens.properties is missing");
            text.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        title = big(image(text.getProperty("title.image")));
        ending = big(image(text.getProperty("ending.image")));
        titleApol = optional(text.getProperty("title.image"));
        endingApol = optional(text.getProperty("ending.image"));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) panel[r][c] = image("ui/panel_r" + r + "_c" + c + ".png");
        for (int s = 0; s < 4; s++) for (int c = 0; c < 3; c++) button[s][c] = image("ui/button_" + STATES[s] + "_c" + c + ".png");
    }

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = TitleArt.class.getResourceAsStream("titleending/" + path)) {
            if (in == null) throw new IOException(path + " is missing");
            BufferedImage img = ImageIO.read(in);
            if (img == null) throw new IOException(path + " is not a picture");
            return img;
        }
    }

    /** The Apol version of a picture (the name with _apol before .png), or null if it does not exist. */
    private static BufferedImage optional(String path) {
        try { String a = path.replace(".png", "_apol.png"); return TitleArt.class.getResource("titleending/" + a) == null ? null : big(image(a)); }
        catch (IOException e) { return null; }
    }

    private static BufferedImage hero(BufferedImage bokbok, BufferedImage apol) {
        return GameSettings.getGender() == sugilanon.core.Gender.GIRL && apol != null ? apol : bokbok;
    }

    private static BufferedImage big(BufferedImage src) {
        BufferedImage out = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, 1280, 720, null);
        g.dispose();
        return out;
    }

    /** The art, or null when the pack is not available (reported once). */
    public static synchronized TitleArt get() {
        if (instance == null && !failed) {
            try { instance = new TitleArt(); }
            catch (IOException | RuntimeException e) { failed = true; System.err.println("[title] the title and ending pictures are not available: " + e.getMessage()); }
        }
        return instance;
    }

    // ------------------------------------------------------------------ small helpers
    private static double ease(double v) { v = Math.max(0, Math.min(1, v)); return v * v * (3 - 2 * v); }

    private static Graphics2D setup(Graphics2D g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.scale(K, K);                                                     // from here on: picture pixels (1024 x 576)
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        return g;
    }

    private static void picture(Graphics2D g, BufferedImage img) {
        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);     // already the right size: a plain copy
        g.drawImage(img, 0, 0, 1024, 576, null);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
    }

    private static void label(Graphics2D g, String s, double x, double y, float size, boolean bold, Color col) {
        g.setFont(SANS.deriveFont(bold ? Font.BOLD : Font.PLAIN, size));
        g.setColor(new Color(0, 0, 0, 120));
        g.drawString(s, (float) x + 1.5f, (float) y + 1.5f);
        g.setColor(col);
        g.drawString(s, (float) x, (float) y);
    }

    private Shape glyphs(Graphics2D g, String s, double x, double y, float size) {
        return SANS.deriveFont(Font.BOLD, size).createGlyphVector(g.getFontRenderContext(), s).getOutline((float) x, (float) y);
    }

    private void heading(Graphics2D g, Shape shape, double shine) {
        g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(INK);
        g.draw(shape);
        g.setColor(GOLD);
        g.fill(shape);
        if (shine >= 0) {                                                  // a bright band sweeps over the letters now and then
            Shape keep = g.getClip();
            g.clip(shape);
            Rectangle2D b = shape.getBounds2D();
            double x = b.getX() - 120 + shine * (b.getWidth() + 240);
            g.setPaint(new GradientPaint((float) x, 0, new Color(255, 255, 255, 0), (float) (x + 70), 0, new Color(255, 252, 225, 150), true));
            g.fill(new Rectangle2D.Double(x, b.getY(), 140, b.getHeight()));
            g.setPaint(null);
            g.setClip(keep);
        }
    }

    private void glow(Graphics2D g, double cx, double cy, double r, Color col, double alpha) {
        if (alpha <= 0.01) return;
        g.setPaint(new RadialGradientPaint((float) cx, (float) cy, (float) r, new float[] { 0f, 1f }, new Color[] { new Color(col.getRed(), col.getGreen(), col.getBlue(), (int) (255 * Math.min(1, alpha))), new Color(col.getRed(), col.getGreen(), col.getBlue(), 0) }));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.setPaint(null);
    }

    /** A woodland button: three pieces (corner, stretched middle, corner), then the label. */
    private void button(Graphics2D g, double x, double y, double w, double h, String caption, int state, float size) {
        double[] cw = { 64, w - 128, 64 };
        double dx = x;
        for (int c = 0; c < 3; c++) {
            AffineTransform at = new AffineTransform();
            at.translate(dx, y);
            at.scale(cw[c] / 64.0, h / 64.0);
            g.drawImage(button[state][c], at, null);
            dx += cw[c];
        }
        g.setFont(SANS.deriveFont(Font.BOLD, size));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(new Color(state == 3 ? 0x849e8d : 0xf1dfaa));
        g.drawString(caption, (float) (x + (w - fm.stringWidth(caption)) / 2), (float) (y + (h - fm.getHeight()) / 2 + fm.getAscent()));
    }

    private void frame(Graphics2D g, double x, double y, double w, double h) {
        double[] cw = { 64, w - 128, 64 }, ch = { 64, h - 128, 64 };
        double dx = x;
        for (int c = 0; c < 3; c++) {
            double dy = y;
            for (int r = 0; r < 3; r++) {
                if (ch[r] > 0) {
                    AffineTransform at = new AffineTransform();
                    at.translate(dx, dy);
                    at.scale(cw[c] / 64.0, ch[r] / 64.0);
                    g.drawImage(panel[r][c], at, null);
                }
                dy += ch[r];
            }
            dx += cw[c];
        }
    }

    private static List<String> wrap(FontMetrics fm, String value, int width) {
        List<String> lines = new ArrayList<>();
        String cur = "";
        for (String word : value.split("\\s+")) {
            String trial = cur.isEmpty() ? word : cur + " " + word;
            if (!cur.isEmpty() && fm.stringWidth(trial) > width) { lines.add(cur); cur = word; } else cur = trial;
        }
        if (!cur.isEmpty()) lines.add(cur);
        return lines;
    }

    // ------------------------------------------------------------------ the title picture (behind the main menu and every other menu)
    /**
     * Strip-by-strip motion of one part of a picture, so painted things sway without a second set of pictures. The region (picture 1280 x 720
     * pixels) is redrawn in 2-pixel rows, each shifted a little: mode 1 = hangs from the top (vines, hair), mode 2 = grows from the ground (ferns),
     * mode 3 = a gentle up-and-down breath. The shift fades to nothing at the fixed edge, so there is no seam.
     */
    private static void sway(Graphics2D g, BufferedImage img, int x0, int y0, int x1, int y1, double amp, double speed, double phase, int mode, double t) {
        final double S = 1024.0 / 1280.0;
        for (int y = y0; y < y1; y += 2) {
            double k = (y - y0) / (double) (y1 - y0), w = mode == 1 ? k : mode == 2 ? 1 - k : 1 - Math.abs(k - 0.5) * 0.4;
            double off = amp * w * Math.sin(t * speed + y * 0.04 + phase), dx = mode == 3 ? 0 : off, dy = mode == 3 ? -amp * w * (0.5 + 0.5 * Math.sin(t * speed + phase)) : 0;
            g.drawImage(img, (int) Math.round((x0 + dx) * S * 8) / 8, (int) Math.round((y + dy) * S * 8) / 8, (int) Math.round((x1 + dx) * S * 8) / 8, (int) Math.round((y + 2 + dy) * S * 8) / 8, x0, y, x1, y + 2, null);
        }
    }

    /** The small, quiet life of the title picture: leaves and vines sway, the hero breathes, his headband and hair move, light shafts and mist drift. */
    private static void alive(Graphics2D g, BufferedImage pic, double t) {
        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        sway(g, pic, 380, 0, 900, 90, 2.2, 0.9, 0.0, 1, t);                         // the leaves of the great branch
        sway(g, pic, 1160, 0, 1280, 120, 2.0, 1.1, 1.3, 1, t);
        sway(g, pic, 872, 90, 1010, 320, 4.0, 0.8, 0.6, 1, t);                      // the hanging vines
        sway(g, pic, 780, 356, 925, 604, 1.6, 1.5, 0.0, 3, t);                      // the hero breathes
        sway(g, pic, 770, 372, 850, 420, 4.5, 3.4, 0.4, 0, t);                      // his red headband flutters
        sway(g, pic, 780, 398, 870, 478, 3.0, 1.9, 1.0, 1, t);                      // and his long hair
        sway(g, pic, 1090, 470, 1280, 700, 3.0, 1.2, 2.0, 2, t);                    // ferns on the right
        sway(g, pic, 560, 480, 780, 700, 2.4, 1.0, 0.7, 2, t);
        sway(g, pic, 0, 500, 300, 690, 2.6, 0.9, 3.0, 2, t);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old != null ? old : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        for (int i = 0; i < 3; i++) {                                               // slanting moonlight shafts, breathing softly
            double a = 0.035 + 0.03 * (0.5 + 0.5 * Math.sin(t * (0.6 + i * 0.25) + i * 2)), x = 560 + i * 62;
            g.setPaint(new GradientPaint((float) x, 150f, new Color(190, 255, 245, (int) (255 * a)), (float) (x - 120), 470f, new Color(190, 255, 245, 0)));
            g.fill(new java.awt.Polygon(new int[] { (int) x, (int) (x + 50), (int) (x - 70), (int) (x - 190) }, new int[] { 150, 150, 470, 470 }, 4));
        }
        g.setPaint(null);
        for (int i = 0; i < 4; i++) {                                               // low mist drifting over the ground
            double x = ((t * (6 + i * 3) + i * 300) % 1500) - 250, y = 440 + i * 26;
            g.setPaint(new java.awt.RadialGradientPaint((float) x, (float) y, 200f, new float[] { 0f, 1f }, new Color[] { new Color(150, 220, 215, 22), new Color(150, 220, 215, 0) }));
            g.fill(new Rectangle2D.Double(x - 200, y - 28, 400, 56));
        }
        g.setPaint(null);
    }

    /** The moonlit balete with its gentle life: a pulsing moon and passage glow and drifting fireflies. */
    public void drawBackground(Graphics2D g0, long tick) {
        Graphics2D g = setup(g0);
        BufferedImage pic = hero(title, titleApol);
        picture(g, pic);                                                     // the picture with the chosen hero
        double t = tick / 60.0;
        alive(g, pic, t);
        glow(g, 520, 90, 54 + 5 * Math.sin(t * 1.3), new Color(150, 255, 240), 0.22 + 0.08 * Math.sin(t * 1.3));          // the moon
        glow(g, 905, 405, 56 + 6 * Math.sin(t * 2.0), new Color(90, 255, 230), 0.22 + 0.12 * Math.sin(t * 2.0));         // the glowing passage
        for (int i = 0; i < 12; i++) {                                                                                     // fireflies
            double x = 80 + ((i * 197) % 700) + 22 * Math.sin(t * (0.3 + 0.05 * i) + i), y = 250 + ((i * 83) % 260) + 14 * Math.cos(t * (0.4 + 0.04 * i) + i * 2);
            double tw = 0.5 + 0.5 * Math.sin(t * (1.4 + 0.2 * (i % 4)) + i * 3);
            glow(g, x, y, 9, new Color(255, 245, 150), 0.7 * tw);
            g.setColor(new Color(255, 250, 200, (int) (255 * tw)));
            g.fill(new Rectangle2D.Double(x - 1.5, y - 1.5, 3, 3));
        }
        g.dispose();
    }

    /**
     * The main menu, in the style of the reference video: the blood-splattered, dripping SUGILANON logo at the top left, a column of plates
     * (white letters, gold + sliding arrow for the chosen one) on the left, the version at the top right, and the moonlit balete behind.
     * @param disabledIndex menu item that is locked (LOAD GAME without a save), or -1
     */
    public void drawMain(Graphics2D g0, sugilanon.menu.Menu menu, long tick, int disabledIndex, String info) {
        drawBackground(g0, tick);
        Graphics2D t = (Graphics2D) g0.create();                              // the logo at its own pixel size (always crisp)
        t.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        t.translate(5, 7);
        MenuTitle.draw(t, 0, 0, tick);
        t.dispose();
        String ver = sugilanon.core.GameConfig.VERSION_LABEL;
        MenuFont.draw(g0, ver, 316 - MenuFont.width(ver, 0.55, 1.3), 3, 0.55, new Color(226, 222, 248), 1.3);
        int n = menu.size();
        double pitch = 15.5, y0 = 70, x0 = 10, w = 92;
        for (int i = 0; i < n; i++) sugilanon.core.Pointer.menuItem(menu, i, x0, y0 + i * pitch, w, pitch);
        for (int i = 0; i < n; i++)
            MenuStyle.button(g0, x0, y0 + i * pitch, w, pitch, menu.getItem(i).toUpperCase(), i == menu.getSelected(), tick, 0.85, 2.2, i != disabledIndex);
        if (info != null && !info.isEmpty())
            MenuFont.draw(g0, info.toUpperCase(), x0, y0 + n * pitch + 1, 0.55, new Color(214, 200, 220), 1.2);
    }

    // ------------------------------------------------------------------ the ending
    /** The homecoming: the village, the heading, and the caption frame with the button back to the title. age = frames since it appeared. */
    public void drawEnding(Graphics2D g0, long tick, int age, String captionText) {
        Graphics2D g = setup(g0);
        picture(g, hero(ending, endingApol));
        double t = tick / 60.0;
        glow(g, 122, 215, 70 + 6 * Math.sin(t), new Color(255, 220, 120), 0.2 + 0.07 * Math.sin(t));                          // the setting sun
        for (int i = 0; i < 10; i++) {                                                                                     // warm specks drifting in the light
            double x = ((i * 131 + t * 12) % 1100) - 40, y = 160 + ((i * 71) % 260) + 12 * Math.sin(t * 0.8 + i);
            g.setColor(new Color(255, 240, 180, (int) (90 + 70 * Math.sin(t * 1.5 + i))));
            g.fill(new Rectangle2D.Double(x, y, 3, 3));
        }
        g.dispose();
        // ---- everything below is drawn in game units, in the bronze-and-glass style of the rest of the game
        Graphics2D u = (Graphics2D) g0.create();
        u.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        double bar = 9 * ease(age / 30.0);                                                                                  // cinema bars slide in
        u.setColor(Color.BLACK); u.fill(new Rectangle2D.Double(0, 0, 320, bar)); u.fill(new Rectangle2D.Double(0, 180 - bar, 320, bar));
        for (double k = 0; k < 40; k += 1) { u.setColor(new Color(4, 8, 12, (int) (110 * (1 - k / 40.0) * ease(age / 40.0)))); u.fill(new Rectangle2D.Double(0, bar + k, 320, 1.05)); }   // a soft shadow under the top bar, for the heading
        // the heading, typed, with a gold line and a subheading between diamonds
        String head = text.getProperty("ending.heading", "").toUpperCase(), sub = text.getProperty("ending.subheading", "").toUpperCase();
        int shown = (int) Math.max(0, Math.min(head.length(), (age - 14) * 0.7));
        double hps = 2.7, hw = MenuFont.width(head, hps, 1.8), hx = 160 - hw / 2, hy = 17;
        String part = head.substring(0, shown);
        MenuFont.draw(u, part, hx + 1.4, hy + 1.4, hps, new Color(10, 30, 28, 220), 1.8);
        MenuFont.draw(u, part, hx, hy, hps, new Color(255, 236, 190), 1.8);
        double la = ease((age - 40) / 24.0), lw = hw * 0.55 * la, ly = hy + MenuFont.GLYPH_H * hps + 4;
        u.setColor(new Color(236, 186, 92, 220)); u.fill(new Rectangle2D.Double(160 - lw - 30, ly, lw, 0.6)); u.fill(new Rectangle2D.Double(160 + 30, ly, lw, 0.6));
        double sa = ease((age - 44) / 20.0);
        MenuFont.drawCentered(u, sub, 160, ly + 3.4, 0.72, new Color(255, 214, 120, (int) (255 * sa)), new Color(10, 30, 28, (int) (200 * sa)), 2.4);
        Plates.diamond(u, 160 - MenuFont.width(sub, 0.72, 2.4) / 2 - 7, ly + 6.2, 2.0, new Color(255, 226, 150, (int) (255 * sa)));
        Plates.diamond(u, 160 + MenuFont.width(sub, 0.72, 2.4) / 2 + 7, ly + 6.2, 2.0, new Color(255, 226, 150, (int) (255 * sa)));
        // the caption plate slides up with a title tab, the story, and the way back
        double rise = ease((age - 20) / 40.0);
        u.translate(0, (1 - rise) * 60);
        u.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) rise));
        double px = 8, py = 125, pw = 304, ph = 43;
        Plates.glass(u, px, py, pw, ph, 226);
        Plates.tab(u, px + 12, py, text.getProperty("ending.caption_heading", "").toUpperCase());
        u.dispose();
        Graphics2D b = setup(g0);                                                                                           // the story text in a readable face, in picture pixels
        b.translate(0, (1 - rise) * 60 / K);
        b.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) rise));
        b.setFont(SANS.deriveFont(Font.PLAIN, 19f));
        List<String> lines = wrap(b.getFontMetrics(), captionText, 640);
        for (int i = 0; i < Math.min(3, lines.size()); i++) label(b, lines.get(i), 40, 440 + i * 25, 19f, false, CREAM);
        b.dispose();
        Graphics2D v = (Graphics2D) g0.create();
        v.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        v.translate(0, (1 - rise) * 60);
        v.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) rise));
        double bx = 232, by = 133, bw = 72, bh = 17;
        String label = text.getProperty("ending.button", "Return to title").toUpperCase();
        sugilanon.core.Pointer.key(bx, by + (1 - rise) * 60, bw, bh, java.awt.event.KeyEvent.VK_ENTER);
        MenuStyle.button(v, bx, by, bw, bh, label, true, tick, 0.68, 1.3, true);
        Plates.hint(v, "ENTER", "CONTINUE", bx + 8, by + bh + 3.5, true);
        v.dispose();
    }

    public String endingCaption() { return GameSettings.getGender().tell(text.getProperty("ending.caption", "")); }
}

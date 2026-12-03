package sugilanon.menu;

import sugilanon.core.Input;
import sugilanon.world.World;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.event.KeyEvent;
import java.io.InputStream;

/**
 * THE OPENING OF THE GAME: black, then the KAIRO logo fades in and out, then the SUGILANON logo fades in and out, and the main menu follows.
 * Each logo breathes (a very slow zoom) over a soft glow with a few floating sparks. ENTER, SPACE or ESC skips it.
 * The pictures are shrunk once, with smoothing, to the exact size they are shown at, so they stay clean.
 */
public final class LogoSplash {
    private static final int VIEW_W = World.VIEW_W, VIEW_H = World.VIEW_H;
    // the timeline, in frames (60 per second)
    private static final int BLACK = 28, K_IN = 62, K_HOLD = 104, K_OUT = 52, GAP = 22, S_IN = 72, S_HOLD = 140, S_OUT = 58;
    private static final int K_START = BLACK, S_START = K_START + K_IN + K_HOLD + K_OUT + GAP, END = S_START + S_IN + S_HOLD + S_OUT + 12;

    private final BufferedImage kairo = load("kairo_logo.png", 0.74, true), sugilanon = load("sugilanon_logo.png", 0.86, false);
    private int age;

    static BufferedImage load(String name, double widthFraction, boolean blackIsClear) {
        try (InputStream in = LogoSplash.class.getResourceAsStream("/sugilanon/intro/logos/" + name)) {
            if (in == null) return null;
            BufferedImage src = ImageIO.read(in);
            if (blackIsClear) {                                                          // the KAIRO picture sits on black: turn the black into transparency so no box shows
                BufferedImage k = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < src.getHeight(); y++) for (int x = 0; x < src.getWidth(); x++) {
                    int p = src.getRGB(x, y), r = (p >> 16) & 255, gg = (p >> 8) & 255, b = p & 255, m = Math.max(r, Math.max(gg, b));
                    int al = Math.max(0, Math.min(255, (m - 10) * 255 / 40));
                    k.setRGB(x, y, al << 24 | (p & 0xFFFFFF));
                }
                src = k;
            }
            int w = (int) (VIEW_W * 4 * widthFraction), h = src.getHeight() * w / src.getWidth();
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            Image half = src.getScaledInstance(w, h, Image.SCALE_AREA_AVERAGING);        // averaging keeps the thin ornaments clean
            g.drawImage(half, 0, 0, null);
            g.dispose();
            return out;
        } catch (Exception e) { return null; }
    }

    /** Advances one frame. True when the opening is over (or was skipped). */
    public boolean update(Input in) {
        age++;
        boolean skip = in.consume(KeyEvent.VK_ENTER) | in.consume(KeyEvent.VK_SPACE) | in.consume(KeyEvent.VK_ESCAPE);
        return skip || age >= END || (kairo == null && sugilanon == null);
    }

    /** True from the moment the SUGILANON logo appears: the title music begins then. */
    public boolean titleMusicNow() { return age >= S_START + 10; }

    private static double fade(int t, int in, int hold, int out) {
        if (t < 0) return 0;
        if (t < in) { double k = t / (double) in; return k * k * (3 - 2 * k); }
        if (t < in + hold) return 1;
        if (t < in + hold + out) { double k = 1 - (t - in - hold) / (double) out; return k * k * (3 - 2 * k); }
        return 0;
    }

    public void draw(Graphics2D g) {
        g.setColor(Color.BLACK);
        g.fill(new Rectangle2D.Double(0, 0, VIEW_W, VIEW_H));
        double a1 = fade(age - K_START, K_IN, K_HOLD, K_OUT), a2 = fade(age - S_START, S_IN, S_HOLD, S_OUT);
        if (a1 > 0.001) logo(g, kairo, a1, age - K_START, new Color(210, 180, 120), 0.7);
        if (a2 > 0.001) logo(g, sugilanon, a2, age - S_START, new Color(230, 140, 60), 0.9);
    }

    private void logo(Graphics2D g, BufferedImage img, double a, int t, Color glowColor, double glowStrength) {
        if (img == null) return;
        double life = t / (double) (K_IN + K_HOLD + K_OUT), zoom = 1.0 + 0.045 * life;
        double w = img.getWidth() / 4.0 * zoom, h = img.getHeight() / 4.0 * zoom, x = (VIEW_W - w) / 2.0, y = (VIEW_H - h) / 2.0 - 2;
        Composite keep = g.getComposite();
        g.setPaint(new RadialGradientPaint((float) (VIEW_W / 2.0), (float) (VIEW_H / 2.0), 150f, new float[] { 0f, 1f },
                new Color[] { new Color(glowColor.getRed(), glowColor.getGreen(), glowColor.getBlue(), (int) (60 * a * glowStrength)), new Color(glowColor.getRed(), glowColor.getGreen(), glowColor.getBlue(), 0) }));
        g.fill(new Rectangle2D.Double(0, 0, VIEW_W, VIEW_H));
        g.setPaint(null);
        Object oldI = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, a))));
        g.drawImage(img, (int) Math.round(x * 4) / 4, (int) Math.round(y * 4) / 4, (int) Math.round(w), (int) Math.round(h), null);
        g.setComposite(keep);
        if (oldI != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldI);
        for (int i = 0; i < 14; i++) {                                                    // sparks floating up through the logo
            double px = ((i * 53 + 17) % 280) + 20 + Math.sin((t + i * 11) * 0.03) * 4, py = VIEW_H - ((t * (0.18 + (i % 4) * 0.05) + i * 31) % (VIEW_H + 10)) + 5;
            double tw = 0.5 + 0.5 * Math.sin((t + i * 7) * 0.12);
            g.setColor(new Color(glowColor.getRed(), Math.min(255, glowColor.getGreen() + 50), Math.min(255, glowColor.getBlue() + 40), (int) (190 * tw * a)));
            g.fill(new Rectangle2D.Double(px, py, 1, 1));
        }
    }
}

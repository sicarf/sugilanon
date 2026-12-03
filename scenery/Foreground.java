package sugilanon.scenery;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * THE SCROLLING FOREGROUND: dark silhouettes that slide past FASTER than the ground (grass, spikes, vines, roots) so the
 * scene has real depth. One tiling strip per art pack is drawn once in code (hard-edged pixel art, a few shades, no
 * smoothing). A strip hugs the bottom edge of the screen and another hangs from the top; both stay small so they never
 * hide the hero or the monsters.
 */
public final class Foreground {
    private static final int W = 1280;                                  // game units in one repeat of the strip
    private static final Map<String, BufferedImage[]> CACHE = new HashMap<>();
    private static final double SPEED = 1.45;                           // how much faster than the world the foreground moves

    private Foreground() { }

    /** Style of one pack: silhouette colours and the shapes of the blades at the bottom and the hangings at the top. */
    private static final class Style {
        final Color dark, mid; final int bottom, top; final int bladeMax, hangMax, density, hangDensity;
        Style(Color dark, Color mid, int bottom, int top, int bladeMax, int hangMax, int density, int hangDensity) {
            this.dark = dark; this.mid = mid; this.bottom = bottom; this.top = top; this.bladeMax = bladeMax; this.hangMax = hangMax; this.density = density; this.hangDensity = hangDensity;
        }
    }

    // bottom: 0 grass blades, 1 stone spikes, 2 bone spikes, 3 dead grass with crosses; top: 0 none, 1 vines, 2 stalactites, 3 roots
    private static Style style(String pack) {
        switch (pack) {
            case "forest":    return new Style(new Color(6, 28, 14), new Color(14, 56, 24), 0, 1, 11, 12, 15, 5);
            case "sunset":    return new Style(new Color(30, 10, 8), new Color(60, 22, 14), 0, 3, 9, 14, 13, 3);
            case "cave":      return new Style(new Color(10, 6, 28), new Color(26, 16, 60), 1, 2, 12, 16, 7, 6);
            case "graveyard": return new Style(new Color(4, 8, 16), new Color(12, 20, 34), 3, 3, 11, 14, 14, 3);
            case "lair":      return new Style(new Color(14, 4, 2), new Color(40, 14, 6), 2, 2, 12, 15, 9, 6);
            default:          return new Style(new Color(22, 0, 0), new Color(60, 4, 4), 1, 0, 13, 0, 8, 0);
        }
    }

    private static synchronized BufferedImage[] strips(String pack) {
        BufferedImage[] s = CACHE.get(pack);
        if (s != null) return s;
        Style st = style(pack);
        Random rnd = new Random(pack.hashCode() * 31L + 7);
        BufferedImage bot = new BufferedImage(W * 4, 34 * 4, BufferedImage.TYPE_INT_ARGB);
        BufferedImage top = new BufferedImage(W * 4, 24 * 4, BufferedImage.TYPE_INT_ARGB);
        paintBottom(bot, st, rnd);
        if (st.top != 0 || st.hangMax > 0) paintTop(top, st, rnd);
        s = new BufferedImage[] { bot, st.hangMax > 0 ? top : null };
        CACHE.put(pack, s);
        return s;
    }

    /** Picture-pixel helper: a filled column, clipped to the image, with wrap-around so the strip tiles. */
    private static void col(BufferedImage im, int x, int y0, int y1, Color c) {
        x = ((x % im.getWidth()) + im.getWidth()) % im.getWidth();
        for (int y = Math.max(0, y0); y <= Math.min(im.getHeight() - 1, y1); y++) im.setRGB(x, y, c.getRGB());
    }

    private static void paintBottom(BufferedImage im, Style st, Random rnd) {
        int h = im.getHeight();
        for (int x = 0; x < im.getWidth(); x += 6 + rnd.nextInt(Math.max(1, st.density * 3))) {
            int ph = (int) ((3 + rnd.nextInt(st.bladeMax)) * 4 * (0.5 + rnd.nextDouble() * 0.7));       // height in picture pixels
            if (rnd.nextInt(8) == 0) ph = (int) (ph * 1.9) + 40;                                              // now and then a tall tuft
            ph = Math.min(ph, h - 2);
            Color c = rnd.nextInt(3) == 0 ? st.mid : st.dark;
            switch (st.bottom) {
                case 0: case 3: {                                             // a leaning blade of grass, 2 px wide at the base, 1 px at the tip
                    int lean = rnd.nextInt(5) - 2, base = 4 + rnd.nextInt(5);
                    for (int i = 0; i < ph; i++) {
                        int bx = x + (int) Math.round(lean * Math.pow(i / (double) ph, 1.6) * 3);
                        int wd = Math.max(1, (int) Math.round(base * (1 - i / (double) ph)));
                        for (int d = 0; d < wd; d++) col(im, bx + d, h - 1 - i, h - 1 - i, d == 0 && i % 5 < 2 && c == st.dark ? st.mid : c);
                    }
                    if (st.bottom == 3 && rnd.nextInt(60) == 0) {             // now and then a tilted cross
                        for (int i = 0; i < 34; i++) col(im, x, h - 1 - i, h - 1 - i, st.dark);
                        for (int i = 0; i < 34; i++) col(im, x + 1, h - 1 - i, h - 1 - i, st.dark);
                        for (int i = -9; i <= 10; i++) { col(im, x + i, h - 26, h - 25, st.dark); }
                    }
                    break;
                }
                case 1: case 2: {                                             // a spike (stone or bone): wide at the base, sharp at the tip
                    int bw = 8 + rnd.nextInt(10);
                    for (int i = 0; i < ph; i++) {
                        int half = (int) Math.round(bw * (1 - i / (double) ph));
                        for (int d = -half; d <= half; d++) col(im, x + d, h - 1 - i, h - 1 - i, d > 0 && i % 7 < 3 ? st.mid : st.dark);
                    }
                    break;
                }
                default: break;
            }
        }
        for (int y = h - 5; y < h; y++) for (int x = 0; x < im.getWidth(); x++) im.setRGB(x, y, st.dark.getRGB());    // a solid base so nothing floats
    }

    private static void paintTop(BufferedImage im, Style st, Random rnd) {
        for (int x = 0; x < im.getWidth(); x += 6 + rnd.nextInt(Math.max(8, st.hangDensity * 14))) {
            int ph = Math.min(im.getHeight() - 1, (int) ((5 + rnd.nextInt(Math.max(1, st.hangMax))) * 4 * (0.6 + rnd.nextDouble() * 0.6)));
            Color c = rnd.nextInt(3) == 0 ? st.mid : st.dark;
            if (st.top == 2) {                                                // stalactite
                int bw = 8 + rnd.nextInt(10);
                for (int i = 0; i < ph; i++) {
                    int half = (int) Math.round(bw * (1 - i / (double) ph));
                    for (int d = -half; d <= half; d++) col(im, x + d, i, i, c);
                }
            } else {                                                          // a vine or root: a thin wobbling line with a leaf or two
                double ph0 = rnd.nextDouble() * 6;
                for (int i = 0; i < ph; i++) {
                    int wob = (int) Math.round(Math.sin(i * 0.18 + ph0) * 2.4);
                    for (int d = 0; d < 3; d++) col(im, x + wob + d, i, i, c);
                    if (st.top == 1 && i > 8 && i % 13 == 0) { for (int d = 0; d < 9; d++) { col(im, x + wob + 3 + d, i + d / 3, i + 2 + d / 3, c); col(im, x + wob - 3 - d, i + 3 + d / 3, i + 5 + d / 3, c); } }
                }
            }
        }
        for (int y = 0; y < 4; y++) for (int x = 0; x < im.getWidth(); x++) im.setRGB(x, y, st.dark.getRGB());
    }

    /** Draws both strips; camX is the camera position in game units. */
    public static void draw(Graphics2D g, String pack, double camX, int viewW, int viewH) {
        BufferedImage[] s = strips(pack);
        EnvArt.nearest(g);
        double off = (camX * SPEED) % W;
        for (int k = 0; k < 2; k++) {
            BufferedImage im = s[k];
            if (im == null) continue;
            double hu = im.getHeight() / 4.0;
            int y = k == 0 ? (int) (viewH - hu + 1) : -1;
            int x = (int) -Math.round(off);
            for (; x < viewW; x += W) g.drawImage(im, x, y, W, (int) hu, null);
            if (off > 0) { /* the loop above starts left of the screen, so the right seam is already covered */ }
        }
    }
}

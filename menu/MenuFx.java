package sugilanon.menu;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Fast soft glows for the menu. A glow is a little picture of a fading disc that is made ONCE (per colour and size) and then
 * copied to the screen with the wanted strength - far quicker than building a gradient fill 60 times a second.
 */
final class MenuFx {
    private static final Map<Long, BufferedImage> CACHE = new HashMap<>();

    private MenuFx() { }

    /** A picture of a fading oval, w by h pixels (made once per colour and size). */
    private static BufferedImage oval(int rgb, int w, int h) {
        long key = ((long) (rgb & 0xFFFFFF) << 24) | ((long) w << 12) | h;
        BufferedImage img = CACHE.get(key);
        if (img == null) {
            img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            int[] px = new int[w * h];
            double rx = w / 2.0, ry = h / 2.0;
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++) {
                    double dist = Math.hypot((x + 0.5 - rx) / rx, (y + 0.5 - ry) / ry);
                    int a = dist >= 1 ? 0 : (int) (255 * (1 - dist));
                    px[y * w + x] = (a << 24) | (rgb & 0xFFFFFF);
                }
            img.setRGB(0, 0, w, h, px, 0, w);
            CACHE.put(key, img);
        }
        return img;
    }

    /** A soft glowing disc (or oval) centred on x,y in game units. alpha 0..255 is the strength at the middle. */
    static void glow(Graphics2D g, double x, double y, double rx, double ry, Color c, int alpha) {
        if (alpha <= 0) return;
        AffineTransform at = g.getTransform();
        double k = Math.max(1.0, at.getScaleX());
        int w = Math.max(8, ((int) Math.round(rx * 2 * k / 8.0)) * 8), h = Math.max(8, ((int) Math.round(ry * 2 * k / 8.0)) * 8);    // sizes are rounded so only a few pictures are ever made
        BufferedImage img = oval(c.getRGB(), Math.min(w, 1100), Math.min(h, 700));
        Composite old = g.getComposite();
        g.setTransform(new AffineTransform());
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha / 255f)));
        int cx = (int) Math.round(x * k + at.getTranslateX()), cy = (int) Math.round(y * k + at.getTranslateY());
        g.drawImage(img, cx - img.getWidth() / 2, cy - img.getHeight() / 2, null);                                                // an exact copy: no scaling, so it is fast
        g.setComposite(old);
        g.setTransform(at);
    }
}

package sugilanon.world;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/**
 * Dynamic lighting: the level is covered with a soft darkness (with dark corners), and light sources
 * (Bokbok, the portal, lanterns, magic) cut glowing holes in it.
 * The darkness is built once per area and then only copied each frame, which keeps the game fast.
 */
public final class Lighting {
    private static final int MASK_SCALE = 2;
    private final int vw, vh;
    private final BufferedImage mask;
    private final int[] data;
    private Graphics2D mg;
    private int[] base;
    private int baseDarkness = -1, baseTint = -1, baseVignette = -1;

    public Lighting(int vw, int vh) {
        this.vw = vw;
        this.vh = vh;
        this.mask = new BufferedImage(vw * MASK_SCALE, vh * MASK_SCALE, BufferedImage.TYPE_INT_ARGB);
        this.data = ((DataBufferInt) mask.getRaster().getDataBuffer()).getData();
    }

    /** Darkness + vignette for one look, calculated once and remembered. */
    private void buildBase(int darkness, Color tint, int vignette) {
        int w = vw * MASK_SCALE, h = vh * MASK_SCALE;
        base = new int[w * h];
        double d = Math.max(0, Math.min(255, darkness)) / 255.0;
        for (int y = 0; y < h; y++) {
            double ny = (y / (double) h - 0.5) * 2, nx0 = 0;
            for (int x = 0; x < w; x++) {
                double nx = (x / (double) w - 0.5) * 2 * (vw / (double) vh) * 0.62;
                double r = Math.sqrt(nx * nx + ny * ny * 0.95);            // 0 centre .. ~1.1 corner
                double v = Math.max(0, Math.min(1, (r - 0.5) / 0.55));
                v = v * v * (3 - 2 * v) * (vignette / 255.0);                   // smoothstep, as dark as the area wants
                double a = 1 - (1 - d) * (1 - v);
                base[y * w + x] = ((int) Math.round(a * 255) << 24) | (tint.getRed() << 16) | (tint.getGreen() << 8) | tint.getBlue();
            }
        }
        baseDarkness = darkness;
        baseTint = tint.getRGB();
        baseVignette = vignette;
    }

    /** Start a new frame: cover everything with darkness of the given strength (0-255), tint and corner darkness. */
    public void begin(int darkness, Color tint, int vignette) {
        if (mg != null) mg.dispose();
        if (base == null || darkness != baseDarkness || tint.getRGB() != baseTint || vignette != baseVignette) buildBase(darkness, tint, vignette);
        System.arraycopy(base, 0, data, 0, base.length);
        mg = mask.createGraphics();
        mg.scale(MASK_SCALE, MASK_SCALE);
    }

    /** A light source: removes darkness around (x,y) in view coordinates (game units). */
    public void punch(double x, double y, double radius, double strength) {
        if (mg == null || radius <= 0.5) return;
        mg.setComposite(AlphaComposite.getInstance(AlphaComposite.DST_OUT, (float) Math.max(0, Math.min(1, strength))));
        mg.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) radius, new float[] { 0f, 0.45f, 1f },
                new Color[] { new Color(0, 0, 0, 255), new Color(0, 0, 0, 150), new Color(0, 0, 0, 0) }));
        mg.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
    }

    /** A coloured glow painted straight onto the picture (warm lantern light, magic, fire). */
    public void glow(Graphics2D g, double x, double y, double radius, Color c, int alpha) {
        if (radius <= 0.5) return;
        java.awt.Paint old = g.getPaint();
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) radius, new float[] { 0f, 1f },
                new Color[] { new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha))),
                              new Color(c.getRed(), c.getGreen(), c.getBlue(), 0) }));
        g.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
        g.setPaint(old);
    }

    /** Draw the finished darkness over the picture. */
    public void render(Graphics2D g) {
        if (mg == null) return;
        mg.dispose();
        mg = null;
        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(mask, 0, 0, vw, vh, null);
        if (old != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
    }
}

package sugilanon.art;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;

/**
 * THE ESPADA NI PANDAY, painted in code: silver blade with a golden ridge, winged gold guard with a red stone, black-and-gold grip.
 * The same two pictures (sword + blue glow) are used in the hero's hand, on the HUD and in the "you received it" scene.
 */
public final class EspadaArt {
    private static final int W = 64, H = 200, PAD = 28;
    private static final double GRIP_X = 32, GRIP_Y = 160, TIP_Y = 4;
    private static BufferedImage sword, glow;

    private EspadaArt() { }

    private static void build() {
        if (sword != null) return;
        sword = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sword.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color dark = new Color(46, 36, 30), gold = new Color(232, 196, 96), goldDark = new Color(150, 112, 40), goldLight = new Color(255, 236, 160);
        // blade
        Path2D blade = poly(32, TIP_Y, 40, 28, 39, 112, 43, 128, 32, 136, 21, 128, 25, 112, 24, 28);
        g.setPaint(new GradientPaint(23, 0, new Color(250, 252, 255), 42, 0, new Color(150, 166, 190)));
        g.fill(blade);
        g.setColor(new Color(70, 80, 100));
        g.setStroke(new BasicStroke(2f));
        g.draw(blade);
        g.setColor(goldDark);
        g.fill(poly(32, 22, 35, 40, 34, 128, 30, 128, 29, 40));
        g.setColor(goldLight);
        g.fill(poly(32, 24, 33, 40, 32, 126, 31, 126, 31, 40));
        // winged guard
        Path2D guard = new Path2D.Double();
        guard.moveTo(32, 124);
        guard.curveTo(40, 138, 52, 138, 58, 116);
        guard.curveTo(66, 138, 52, 152, 38, 148);
        guard.lineTo(26, 148);
        guard.curveTo(12, 152, -2, 138, 6, 116);
        guard.curveTo(12, 138, 24, 138, 32, 124);
        guard.closePath();
        g.setPaint(new GradientPaint(0, 116, goldLight, 0, 152, goldDark));
        g.fill(guard);
        g.setColor(dark);
        g.setStroke(new BasicStroke(1.6f));
        g.draw(guard);
        g.setColor(new Color(150, 20, 30));
        g.fill(poly(32, 132, 37, 141, 32, 150, 27, 141));
        g.setColor(new Color(255, 110, 100));
        g.fill(new Ellipse2D.Double(29.5, 137, 3, 4));
        // grip with gold bands
        g.setColor(new Color(26, 20, 22));
        g.fill(new Rectangle2D.Double(27, 149, 10, 30));
        g.setColor(gold);
        for (int y = 153; y < 178; y += 8) g.fill(new Rectangle2D.Double(27, y, 10, 2.6));
        // pommel
        Path2D pommel = poly(27, 178, 37, 178, 43, 188, 32, 198, 21, 188);
        g.setColor(gold);
        g.fill(pommel);
        g.setColor(dark);
        g.draw(pommel);
        g.setColor(new Color(170, 24, 34));
        g.fill(new Ellipse2D.Double(29, 184, 6, 7));
        g.dispose();

        // glow = the silhouette in holy blue, blurred a few times
        BufferedImage sil = new BufferedImage(W + PAD * 2, H + PAD * 2, BufferedImage.TYPE_INT_ARGB_PRE);
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++)
                if ((sword.getRGB(x, y) >>> 24) > 100) sil.setRGB(x + PAD, y + PAD, 0xFF3CA8FF);
        float[] k = new float[11 * 11];
        java.util.Arrays.fill(k, 1.35f / k.length);
        ConvolveOp blur = new ConvolveOp(new Kernel(11, 11, k), ConvolveOp.EDGE_ZERO_FILL, null);
        glow = blur.filter(blur.filter(sil, null), null);
    }

    private static Path2D poly(double... p) {
        Path2D path = new Path2D.Double();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) path.lineTo(p[i], p[i + 1]);
        path.closePath();
        return path;
    }

    /**
     * Draws the sword with its grip at (gx, gy), pointing along `angle` (0 = right, -90 degrees = up).
     * `length` is the distance from the grip to the tip. `power` 0..1+ is how brightly it burns blue.
     */
    public static void draw(Graphics2D g, double gx, double gy, double angle, double length, double power, long tick) {
        build();
        double s = length / (GRIP_Y - TIP_Y);
        double pulse = 0.82 + 0.18 * Math.sin(tick * 0.14);
        AffineTransform keepT = g.getTransform();
        Composite keepC = g.getComposite();
        Object keepI = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.translate(gx, gy);
        g.rotate(angle + Math.PI / 2);
        g.scale(s, s);
        g.translate(-GRIP_X, -GRIP_Y);
        if (power > 0) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, power * pulse)));
            g.drawImage(glow, -PAD, -PAD, null);
            g.drawImage(glow, -PAD, -PAD, null);
        }
        g.setComposite(keepC);
        g.drawImage(sword, 0, 0, null);
        if (power > 0) {                                              // a glint of light running up the blade
            double y = 128 - (tick * 3 % 170);
            if (y > 14) {
                g.setColor(new Color(190, 235, 255, 190));
                g.fill(new Ellipse2D.Double(23, y, 18, 7));
                g.setColor(new Color(255, 255, 255, 230));
                g.fill(new Ellipse2D.Double(29, y + 2, 6, 3));
            }
        }
        g.setTransform(keepT);
        if (keepI != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, keepI);
    }

    // ---- where the hero's hand is in every picture of the sheets: { handX, handY, tipX, tipY } in 64x64 picture pixels
    private static final int[][] BOKBOK = {
        {30,41,18,54}, {30,41,18,53}, {30,42,17,54}, {30,42,17,54},             // idle
        {26,37,12,47}, {27,36,14,46}, {25,38,11,50}, {29,37,15,47},             // walk
        {25,44,10,54}, {26,31,13,40}, {26,37,13,46}, {26,45,11,55},             // jump
        {25,41,14,54}, {42,25,52,9}, {49,33,61,31}, {40,40,49,54},              // attack
        {25,40,13,51}, {36,55,47,55}, {25,42,13,51}, {26,41,15,53},             // hurt
        {25,42,15,53}, {36,55,47,55}, {35,53,50,54}, {43,54,56,55}              // death
    };
    private static final int[][] APOL = {
        {42,36,50,50}, {42,36,50,50}, {42,36,50,50}, {42,36,50,50},             // idle
        {42,34,51,27}, {46,27,54,20}, {44,34,52,27}, {44,36,51,29},             // walk
        {43,47,51,41}, {46,30,52,22}, {43,24,49,15}, {46,30,52,22}, {41,48,49,41},   // jump (5)
        {42,36,50,50}, {37,8,24,6}, {46,22,50,10}, {48,27,60,24},               // attack
        {45,27,53,32}, {43,32,54,32},                                           // hurt (2)
        {39,43,49,40}, {41,55,52,55}, {48,56,59,56}, {52,56,62,56}              // death
    };

    /** The hand and blade direction of this frame of the given hero sheet. */
    public static int[] handOf(HeroSheet sheet, int frame) {
        int[][] t = sheet == HeroSheet.APOL ? APOL : BOKBOK;
        return t[Math.floorMod(frame, t.length)];
    }
}

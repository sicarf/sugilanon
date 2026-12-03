package sugilanon.art;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;

/**
 * DEVELOPER TOOL (run once, not part of the game): turns the creature pack's sheets into the darker, scarier sheets
 * the game uses. For every frame it darkens and reddens the picture and adds GLOWING RED EYES (found from the head).
 *
 *   java sugilanon.art.CreatureBaker  <pack folder>  <output folder>
 *   e.g.  .../SugilanonCharacters64Final   src/sugilanon/art/creatures
 *
 * The Kapre gets extra work: it is much darker, and his three extra poses (slam, sweep, kick) are added to the sheet.
 */
public final class CreatureBaker {
    private CreatureBaker() { }

    /** name, frames, eye offset right of the head centre (px), eye height as a fraction of the figure, eye gap, darkness, first frame without eyes */
    private static final Object[][] CREATURES = {
        { "Aswang",       32, 2,  0.20, 3, 0.80, 28 },
        { "Tikbalang",    32, 3,  0.21, 3, 0.78, 28 },
        { "Tiktik",       32, 1,  0.20, 3, 0.80, 28 },
        { "Manananggal",  32, 2,  0.22, 3, 0.76, 28 },
        { "Multo",        32, 2,  0.20, 3, 0.86, 28 },
        { "WildBoar",     32, 6,  0.30, 4, 0.80, 28 },
        { "Kapre",        30, 2,  0.17, 4, 0.58, 26 },
    };

    public static void main(String[] args) throws Exception {
        File pack = new File(args[0]), out = new File(args[1]);
        out.mkdirs();
        for (Object[] c : CREATURES) bake(pack, out, (String) c[0], (Integer) c[1], (Integer) c[2], (Double) c[3], (Integer) c[4], (Double) c[5], (Integer) c[6]);
    }

    private static void bake(File pack, File out, String name, int frames, int eyeDx, double eyeDy, int gap, double dark, int noEyesFrom) throws Exception {
        BufferedImage src = ImageIO.read(new File(pack, name + "/" + name + "Sheet.png"));
        boolean kapre = name.equals("Kapre");
        int total = frames + (kapre ? 3 : 0);
        BufferedImage sheet = new BufferedImage(512, ((total + 7) / 8) * 64, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < total; i++) {
            BufferedImage f = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = f.createGraphics();
            if (i < frames) g.drawImage(src, -(i % 8) * 64, -(i / 8) * 64, null);
            else g.drawImage(ImageIO.read(new File(pack, "Kapre/extra_poses/" + new String[] { "ground_slam", "ground_sweep", "kick" }[i - frames] + ".png")), 0, 0, null);
            g.dispose();
            grade(f, dark, kapre);
            if (i < noEyesFrom || i >= frames) glowEyes(f, eyeDx, eyeDy, gap, kapre ? 1.35 : 1.0);
            Graphics2D gs = sheet.createGraphics();
            gs.drawImage(f, (i % 8) * 64, (i / 8) * 64, null);
            gs.dispose();
        }
        ImageIO.write(sheet, "png", new File(out, name + "Sheet.png"));
        java.util.Properties p = new java.util.Properties();
        try (java.io.InputStream in = Files.newInputStream(new File(pack, name + "/animations.properties").toPath())) { p.load(in); }
        StringBuilder sb = new StringBuilder("# Clip table for " + name + " (frames are 64x64, 8 per row). Made by CreatureBaker from the creature pack.\n");
        sb.append("sheet.columns=8\nframes=").append(total).append('\n');
        for (String k : new java.util.TreeSet<>(p.stringPropertyNames())) {
            if (k.endsWith(".frames") || k.endsWith(".anchors") || k.startsWith("frame.") || k.startsWith("sheet")) continue;
            sb.append(k).append('=').append(p.getProperty(k)).append('\n');
        }
        if (kapre) sb.append("# extra poses added after the clips: 30 = ground slam, 31 = ground sweep, 32 = kick\n");
        Files.writeString(new File(out, name + ".properties").toPath(), sb.toString());
        System.out.println("baked " + name + " (" + total + " frames)");
    }

    // ------------------------------------------------------------------ colour grading
    private static void grade(BufferedImage f, double dark, boolean kapre) {
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int c = f.getRGB(x, y), a = c >>> 24;
                if (a == 0) continue;
                double r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
                double l = 0.299 * r + 0.587 * g + 0.114 * b;
                double sat = kapre ? 0.55 : 0.85;                                      // drained of life
                r = l + (r - l) * sat; g = l + (g - l) * sat; b = l + (b - l) * sat;
                r = (r - 110) * 1.22 + 110; g = (g - 110) * 1.22 + 110; b = (b - 110) * 1.22 + 110;   // more contrast
                double shade = dark * (0.78 + 0.22 * Math.min(1.0, y / 40.0 + 0.1));  // a little darker toward the feet
                r = r * shade; g = g * shade; b = b * shade;
                double tr = kapre ? 0.3 : 0.14;                                        // blood-red tint in the shadows
                double dk = 1.0 - Math.min(1.0, l / 170.0);
                r += 70 * tr * dk + 6; g -= 8 * tr * dk; b -= 8 * tr * dk;
                f.setRGB(x, y, (a << 24) | (cl(r) << 16) | (cl(g) << 8) | cl(b));
            }
        }
    }

    private static int cl(double v) { return Math.max(0, Math.min(255, (int) v)); }

    // ------------------------------------------------------------------ glowing red eyes
    private static void glowEyes(BufferedImage f, int dx, double dyFrac, int gap, double power) {
        int x0 = 64, y0 = 64, x1 = -1, y1 = -1;
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if ((f.getRGB(x, y) >>> 24) > 40) { x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); }
        if (x1 < 0) return;
        int h = y1 - y0 + 1;
        double sx = 0; int n = 0;
        for (int y = y0; y < y0 + Math.max(3, h / 6); y++) for (int x = x0; x <= x1; x++) if ((f.getRGB(x, y) >>> 24) > 40) { sx += x; n++; }
        if (n < 6) return;                                                             // nothing that looks like a head
        int ex = (int) Math.round(sx / n + dx), ey = (int) Math.round(y0 + dyFrac * h);
        for (int k = 0; k < 2; k++) {
            int cx = ex + k * gap - gap / 2;
            for (int oy = -2; oy <= 2; oy++) for (int ox = -2; ox <= 2; ox++) {         // soft red glow around the eye
                int dist = Math.abs(ox) + Math.abs(oy);
                if (dist == 0 || dist > 3) continue;
                blend(f, cx + ox, ey + oy, 255, 30, 20, (int) ((dist == 1 ? 120 : dist == 2 ? 60 : 26) * power));
            }
            blend(f, cx, ey, 255, 20, 14, 255);
            blend(f, cx, ey - 1, 255, 120, 90, 150);
            if (power > 1.0) { blend(f, cx + 1, ey, 255, 40, 24, 230); }
        }
    }

    private static void blend(BufferedImage f, int x, int y, int r, int g, int b, int alpha) {
        if (x < 0 || y < 0 || x >= 64 || y >= 64) return;
        int c = f.getRGB(x, y), a = c >>> 24;
        if (a < 40 && alpha < 255) return;                                             // the glow stays on the body, never floats in the air
        double t = Math.min(1.0, alpha / 255.0);
        int nr = (int) (((c >> 16) & 255) * (1 - t) + r * t), ng = (int) (((c >> 8) & 255) * (1 - t) + g * t), nb = (int) ((c & 255) * (1 - t) + b * t);
        f.setRGB(x, y, (Math.max(a, 255) << 24) | (nr << 16) | (ng << 8) | nb);
    }
}

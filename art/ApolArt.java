package sugilanon.art;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * DEV TOOL (not used while playing): makes the Apol versions of the story pictures that show Bokbok.
 * For every picture it (1) removes Bokbok, filling the gap with the picture's own background (exemplar-based inpainting, after
 * Criminisi et al.: the gap is filled patch by patch from its edge inward, each patch copied from the best-matching place of the
 * rest of the picture, edges and lines first), then (2) paints Apol from the hero sheet in his place, scaled to his size, lit to the
 * colours of the scene, with a soft shadow. Work is done at the artist's native 512 x 288 and enlarged 2x (nearest) like the originals.
 * Run once:  java sugilanon.art.ApolArt src/sugilanon   (writes *_apol.png next to the Bokbok pictures)
 */
public final class ApolArt {
    private static final int W = 512, H = 288;

    private ApolArt() { }

    /** One picture: where Bokbok is (polygons around him), and where and how Apol stands. */
    private static final class Job {
        final String in, out;
        final int[][] masks;                 // polygons: x0,y0,x1,y1,...
        final int frame;                     // sheet frame of Apol
        final boolean faceRight;
        final double footX, footY, height;   // her feet (middle, bottom) and her height in native pixels
        final float[] light;                 // colour of the scene's light (multiplies her colours)
        Job(String in, String out, int[][] masks, int frame, boolean faceRight, double footX, double footY, double height, float... light) {
            this.in = in; this.out = out; this.masks = masks; this.frame = frame; this.faceRight = faceRight;
            this.footX = footX; this.footY = footY; this.height = height; this.light = light;
        }
    }

    private static final Job[] JOBS = {
        new Job("intro/opening/scenes/01_village.png", "intro/opening/scenes/01_village_apol.png",
            new int[][] { { 205,119, 210,113, 222,111, 236,113, 247,120, 252,125, 262,127, 263,134, 256,139, 256,147, 252,153, 248,161, 245,167, 249,172, 248,181, 241,185, 240,196, 242,204, 241,210, 229,210, 227,200, 224,197, 220,199, 219,206, 218,210, 204,210, 202,206, 204,200, 196,205, 189,204, 189,197, 197,185, 203,181, 204,172, 204,164, 205,156, 207,150, 209,144, 205,140, 203,130, 205,123 },
                           { 246,124, 266,124, 266,152, 256,168, 246,170 }, { 186,182, 210,182, 210,207, 186,207 } },
            0, false, 226, 207, 100, 1.05f, 1.0f, 0.95f),
        new Job("intro/opening/scenes/02_balete.png", "intro/opening/scenes/02_balete_apol.png",
            new int[][] { { 86,123, 104,122, 118,127, 128,121, 146,120, 152,125, 152,133, 151,141, 158,140, 167,141, 168,148, 161,156, 152,159, 149,166, 153,170, 151,180, 156,188, 160,196, 160,203, 146,204, 142,199, 141,191, 135,193, 128,200, 126,208, 113,208, 112,201, 118,192, 113,189, 104,196, 96,198, 94,194, 105,184, 112,176, 118,172, 120,162, 112,160, 103,160, 97,152, 96,143, 100,139, 90,137, 86,131 },
                           { 100,184, 120,166, 124,172, 120,182, 108,194, 98,198 } },
            0, true, 140, 207, 92, 0.90f, 0.97f, 1.06f),
        new Job("intro/opening/scenes/03_arrival.png", "intro/opening/scenes/03_arrival_apol.png",
            new int[][] { { 168,119, 175,113, 192,113, 200,118, 202,125, 204,132, 202,140, 198,142, 205,148, 212,155, 216,164, 212,172, 208,178, 213,185, 216,192, 212,196, 200,196, 195,190, 188,193, 180,196, 160,196, 156,191, 150,193, 141,191, 140,184, 148,178, 142,172, 136,170, 138,162, 150,158, 144,152, 138,148, 130,145, 126,140, 130,134, 136,130, 148,130, 152,124, 158,122, 164,120 },
                           { 136,110, 178,110, 178,129, 148,129, 138,127 }, { 136,148, 144,148, 144,166, 136,172, 134,170 }, { 138,168, 146,170, 148,182, 138,182 } },
            8, true, 176, 196, 68, 0.92f, 1.02f, 1.05f),
        new Job("menu/titleending/screens/title_background.png", "menu/titleending/screens/title_background_apol.png",
            new int[][] { { 333,143, 346,142, 359,146, 359,156, 357,164, 362,170, 366,180, 367,196, 368,206, 365,214, 363,226, 365,238, 369,243, 360,248, 350,248, 349,238, 347,228, 337,226, 334,236, 335,244, 324,245, 320,241, 326,236, 328,228, 321,224, 313,224, 309,221, 313,212, 320,206, 324,202, 324,196, 330,188, 328,182, 318,181, 310,178, 308,172, 316,167, 322,166, 311,166, 308,164, 308,160, 312,156, 309,152, 318,150, 330,150, 331,146 },
                           { 316,178, 328,178, 328,188, 316,188 }, { 332,232, 338,232, 338,242, 332,242 }, { 360,238, 372,238, 372,248, 360,248 } },
            0, true, 340, 245, 108, 0.80f, 0.95f, 1.03f),
        new Job("menu/titleending/screens/ending_background.png", "menu/titleending/screens/ending_background_apol.png",
            new int[][] { { 320,103, 332,101, 345,103, 351,109, 351,119, 349,128, 347,134, 342,138, 340,145, 344,152, 346,160, 346,168, 349,175, 349,184, 345,190, 341,194, 342,200, 345,206, 352,210, 352,214, 336,214, 334,208, 332,200, 330,196, 328,200, 327,206, 328,212, 313,213, 312,206, 316,202, 314,198, 308,194, 300,194, 296,202, 300,208, 302,198, 308,188, 314,180, 310,170, 306,160, 300,150, 296,142, 294,134, 290,128, 292,122, 300,118, 296,114, 290,122, 285,120, 295,112, 312,116, 316,110 },
                           { 300,108, 316,108, 316,120, 300,120 }, { 300,176, 320,176, 320,206, 300,206 } },
            0, true, 334, 213, 104, 1.05f, 1.0f, 0.95f),
    };

    // ------------------------------------------------------------------ the tool
    public static void main(String[] args) throws IOException {
        File root = new File(args.length > 0 ? args[0] : "src/sugilanon");
        for (Job job : JOBS) {
            BufferedImage big = ImageIO.read(new File(root, job.in));
            BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);              // back to the artist's native size: every second pixel
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) img.setRGB(x, y, big.getRGB(x * 2, y * 2));
            boolean[] mask = mask(job.masks, 2);
            inpaint(img, mask);
            paintApol(img, job);
            BufferedImage out = new BufferedImage(W * 2, H * 2, BufferedImage.TYPE_INT_RGB);      // enlarge 2x, nearest: the same 2 x 2 blocks as the original
            for (int y = 0; y < H * 2; y++) for (int x = 0; x < W * 2; x++) out.setRGB(x, y, img.getRGB(x / 2, y / 2));
            ImageIO.write(out, "png", new File(root, job.out));
            System.out.println("wrote " + job.out);
        }
    }

    /** The pixels inside the polygons, grown by `grow` pixels (to cover the dark outline that a hand-made polygon misses). */
    private static boolean[] mask(int[][] polys, int grow) {
        boolean[] m = new boolean[W * H];
        for (int[] p : polys) {
            Path2D path = new Path2D.Double();
            for (int i = 0; i < p.length; i += 2) { if (i == 0) path.moveTo(p[i], p[i + 1]); else path.lineTo(p[i], p[i + 1]); }
            path.closePath();
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) if (path.contains(x + 0.5, y + 0.5)) m[y * W + x] = true;
        }
        for (int g = 0; g < grow; g++) {
            boolean[] n = m.clone();
            for (int y = 1; y < H - 1; y++) for (int x = 1; x < W - 1; x++)
                if (!m[y * W + x] && (m[y * W + x - 1] || m[y * W + x + 1] || m[(y - 1) * W + x] || m[(y + 1) * W + x])) n[y * W + x] = true;
            m = n;
        }
        return m;
    }

    // ------------------------------------------------------------------ exemplar-based inpainting
    private static final int R = 4;                        // patch radius: patches are 9 x 9

    private static void inpaint(BufferedImage img, boolean[] hole) {
        int[] px = new int[W * H];
        img.getRGB(0, 0, W, H, px, 0, W);
        boolean[] known = new boolean[W * H];
        double[] conf = new double[W * H];
        int minX = W, minY = H, maxX = 0, maxY = 0, remaining = 0;
        for (int i = 0; i < W * H; i++) {
            known[i] = !hole[i];
            conf[i] = known[i] ? 1 : 0;
            if (hole[i]) { remaining++; int x = i % W, y = i / W; minX = Math.min(minX, x); maxX = Math.max(maxX, x); minY = Math.min(minY, y); maxY = Math.max(maxY, y); }
        }
        // where patches may be taken from: a window around the gap (the same light and the same textures)
        int sx0 = Math.max(R, minX - 90), sx1 = Math.min(W - 1 - R, maxX + 90), sy0 = Math.max(R, minY - 70), sy1 = Math.min(H - 1 - R, maxY + 50);
        double[] lum = new double[W * H];
        while (remaining > 0) {
            for (int i = 0; i < W * H; i++) { int c = px[i]; lum[i] = 0.3 * ((c >> 16) & 255) + 0.59 * ((c >> 8) & 255) + 0.11 * (c & 255); }
            // 1) the best place to start: highest confidence x data term on the edge of the gap
            int best = -1;
            double bestP = -1;
            for (int y = Math.max(R, minY - 1); y <= Math.min(H - 1 - R, maxY + 1); y++) for (int x = Math.max(R, minX - 1); x <= Math.min(W - 1 - R, maxX + 1); x++) {
                int i = y * W + x;
                if (known[i]) continue;
                int kn = 0;
                for (int d = 0; d < 4; d++) { int j = i + (d == 0 ? -1 : d == 1 ? 1 : d == 2 ? -W : W); if (known[j]) kn++; }
                if (kn == 0) continue;                                                      // not on the front
                double c = 0;
                for (int dy = -R; dy <= R; dy++) for (int dx = -R; dx <= R; dx++) c += conf[i + dy * W + dx];
                c /= (2 * R + 1) * (2 * R + 1);
                // isophote (the direction of the lines of the picture) and the normal of the front
                double gx = 0, gy = 0;
                int n = 0;
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                    int j = i + dy * W + dx;
                    if (!known[j] || !known[j + 1] || !known[j + W]) continue;
                    double ix = lum[j + 1] - lum[j], iy = lum[j + W] - lum[j];
                    if (ix * ix + iy * iy > gx * gx + gy * gy) { gx = ix; gy = iy; }
                    n++;
                }
                double nx = (known[i + 1] ? 1 : 0) - (known[i - 1] ? 1 : 0), ny = (known[i + W] ? 1 : 0) - (known[i - W] ? 1 : 0), nl = Math.hypot(nx, ny);
                double data = nl == 0 ? 0.001 : Math.abs(-gy * nx / nl + gx * ny / nl) / 255.0 + 0.001;
                double p = c * data;
                if (p > bestP) { bestP = p; best = i; }
            }
            if (best < 0) break;
            int bx = best % W, by = best / W;
            // 2) the best matching patch of the known part of the picture
            long bestCost = Long.MAX_VALUE;
            int bsx = -1, bsy = -1;
            for (int y = sy0; y <= sy1; y++) for (int x = sx0; x <= sx1; x++) {
                if (Math.abs(x - bx) < 3 && Math.abs(y - by) < 3) continue;
                long cost = (long) (14.0 * ((x - bx) * (x - bx) + (y - by) * (y - by)));          // prefer patches from nearby: the same light, the same plants
                boolean ok = true;
                outer:
                for (int dy = -R; dy <= R; dy++) {
                    int row = (y + dy) * W + x, trow = (by + dy) * W + bx;
                    for (int dx = -R; dx <= R; dx++) {
                        if (!known[row + dx]) { ok = false; break outer; }                   // a source patch must be completely known
                        if (known[trow + dx]) {
                            int a = px[row + dx], b = px[trow + dx];
                            int dr = ((a >> 16) & 255) - ((b >> 16) & 255), dg = ((a >> 8) & 255) - ((b >> 8) & 255), db = (a & 255) - (b & 255);
                            cost += dr * dr + dg * dg + db * db;
                            if (cost >= bestCost) { ok = false; break outer; }
                        }
                    }
                }
                if (ok && cost < bestCost) { bestCost = cost; bsx = x; bsy = y; }
            }
            if (bsx < 0) { for (int dy = -R; dy <= R; dy++) for (int dx = -R; dx <= R; dx++) { int i = (by + dy) * W + bx + dx; if (!known[i]) { known[i] = true; remaining--; } } continue; }
            // 3) copy the unknown pixels of the patch
            double c = conf[best];
            double patchConf = 0;
            for (int dy = -R; dy <= R; dy++) for (int dx = -R; dx <= R; dx++) patchConf += conf[best + dy * W + dx];
            patchConf /= (2 * R + 1) * (2 * R + 1);
            for (int dy = -R; dy <= R; dy++) for (int dx = -R; dx <= R; dx++) {
                int i = (by + dy) * W + bx + dx;
                if (known[i]) continue;
                px[i] = px[(bsy + dy) * W + bsx + dx];
                known[i] = true;
                conf[i] = patchConf;
                remaining--;
            }
        }
        img.setRGB(0, 0, W, H, px, 0, W);
    }

    // ------------------------------------------------------------------ painting Apol
    private static void paintApol(BufferedImage img, Job job) {
        HeroSheet apol = HeroSheet.APOL;
        BufferedImage cell = apol.getSprite().getFrame(job.frame);
        // her opaque bounding box
        int x0 = 64, y0 = 64, x1 = -1, y1 = -1;
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if ((cell.getRGB(x, y) >>> 24) > 100) { x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); }
        BufferedImage crop = cell.getSubimage(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
        BufferedImage smooth = PixelArt.scale2x(PixelArt.scale2x(crop));                          // crisp, round corners, 4x
        double k = job.height / crop.getHeight();
        int tw = (int) Math.round(crop.getWidth() * k), th = (int) Math.round(job.height);
        BufferedImage fig = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
        int ss = 1;                                                                              // one sample per pixel (the picture was already smoothed by Scale2x): crisp pixel art
        for (int y = 0; y < th; y++) for (int x = 0; x < tw; x++) {
            double r = 0, g = 0, b = 0, a = 0;
            for (int sy = 0; sy < ss; sy++) for (int sx = 0; sx < ss; sx++) {
                double u = (x + (sx + 0.5) / ss) / k * 4, v = (y + (sy + 0.5) / ss) / k * 4;
                int ix = Math.min(smooth.getWidth() - 1, (int) u), iy = Math.min(smooth.getHeight() - 1, (int) v);
                if (!job.faceRight) ix = smooth.getWidth() - 1 - ix;
                int p = smooth.getRGB(ix, iy);
                double al = (p >>> 24) / 255.0;
                r += ((p >> 16) & 255) * al; g += ((p >> 8) & 255) * al; b += (p & 255) * al; a += al;
            }
            if (a / (ss * ss) < 0.5) continue;                                                   // hard edge: pixel art has no half-transparent pixels
            int R2 = (int) Math.min(255, r / a * job.light[0]), G2 = (int) Math.min(255, g / a * job.light[1]), B2 = (int) Math.min(255, b / a * job.light[2]);
            fig.setRGB(x, y, 0xFF000000 | (R2 << 16) | (G2 << 8) | B2);
        }
        int left = (int) Math.round(job.footX - tw / 2.0), top = (int) Math.round(job.footY - th);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.38f));               // a soft shadow under her feet
        g.setColor(new Color(10, 12, 16));
        g.fill(new Ellipse2D.Double(job.footX - tw * 0.42, job.footY - 3, tw * 0.84, 7));
        g.setComposite(AlphaComposite.SrcOver);
        g.drawImage(fig, left, top, null);
        g.dispose();
    }
}

package sugilanon.art;

import java.awt.image.BufferedImage;

/**
 * A small drawing board for pixel art (used to paint the sprites when the game starts).
 * Colours are ARGB numbers. Shapes can be flat or SHADED (light from the top-left with dithering).
 */
public final class PixelCanvas {
    public final int w, h;
    private final int[] p;

    public PixelCanvas(int w, int h) { this.w = w; this.h = h; this.p = new int[w * h]; }

    // ------------------------------------------------------------ colours
    public static int hex(String rrggbb) { return 0xFF000000 | Integer.parseInt(rrggbb, 16); }
    public static int alpha(int c, int a) { return (c & 0x00FFFFFF) | (Math.max(0, Math.min(255, a)) << 24); }
    private static int ch(int v) { return Math.max(0, Math.min(255, v)); }

    public static int mul(int c, double f) {
        return (c & 0xFF000000) | (ch((int) (((c >> 16) & 255) * f)) << 16) | (ch((int) (((c >> 8) & 255) * f)) << 8) | ch((int) ((c & 255) * f));
    }

    /** 5-step colour ramp from dark to light. Shadows get cooler, highlights warmer. */
    public static int[] ramp(int base) {
        int r = (base >> 16) & 255, g = (base >> 8) & 255, b = base & 255;
        return new int[] {
            0xFF000000 | (ch((int) (r * 0.42)) << 16) | (ch((int) (g * 0.42)) << 8) | ch((int) (b * 0.52 + 6)),
            0xFF000000 | (ch((int) (r * 0.68)) << 16) | (ch((int) (g * 0.68)) << 8) | ch((int) (b * 0.76 + 3)),
            0xFF000000 | (r << 16) | (g << 8) | b,
            0xFF000000 | (ch((int) (r * 1.14 + 12)) << 16) | (ch((int) (g * 1.12 + 9)) << 8) | ch((int) (b * 1.04 + 4)),
            0xFF000000 | (ch((int) (r * 1.30 + 34)) << 16) | (ch((int) (g * 1.26 + 28)) << 8) | ch((int) (b * 1.14 + 20))
        };
    }

    // ------------------------------------------------------------ basic drawing
    public void px(int x, int y, int c) { if (x >= 0 && y >= 0 && x < w && y < h) p[y * w + x] = c; }
    public int get(int x, int y) { return (x >= 0 && y >= 0 && x < w && y < h) ? p[y * w + x] : 0; }
    public boolean solid(int x, int y) { return (get(x, y) >>> 24) > 100; }

    public void rect(int x, int y, int rw, int rh, int c) {
        for (int j = y; j < y + rh; j++) for (int i = x; i < x + rw; i++) px(i, j, c);
    }

    public void line(int x0, int y0, int x1, int y1, int c, int th) {
        int dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0), sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1, err = dx + dy;
        int off = th / 2;
        while (true) {
            rect(x0 - off, y0 - off, th, th, c);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x0 += sx; }
            if (e2 <= dx) { err += dx; y0 += sy; }
        }
    }

    /** Thick line whose brush is round-ish: looks smoother for limbs. */
    public void limb(double x0, double y0, double x1, double y1, double r0, double r1, int[] ramp) {
        int steps = (int) Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) * 2 + 1;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double cx = x0 + (x1 - x0) * t, cy = y0 + (y1 - y0) * t, r = r0 + (r1 - r0) * t;
            shadedEllipse(cx, cy, r, r, ramp, true);
        }
    }

    public void ellipse(double cx, double cy, double rx, double ry, int c) {
        for (int j = (int) (cy - ry) - 1; j <= (int) (cy + ry) + 1; j++)
            for (int i = (int) (cx - rx) - 1; i <= (int) (cx + rx) + 1; i++) {
                double nx = (i - cx) / (rx + 0.35), ny = (j - cy) / (ry + 0.35);
                if (nx * nx + ny * ny <= 1) px(i, j, c);
            }
    }

    private static final int[][] BAYER = { { 0, 8, 2, 10 }, { 12, 4, 14, 6 }, { 3, 11, 1, 9 }, { 15, 7, 13, 5 } };

    private static int pick(int[] ramp, double light, int x, int y) {
        double v = Math.max(0, Math.min(0.999, light)) * (ramp.length - 1);
        int lo = (int) v;
        double frac = v - lo;
        double f = Math.max(0, Math.min(1, (frac - 0.3) / 0.4));          // dither only near the boundary
        if (lo + 1 < ramp.length && f * 16 > BAYER[y & 3][x & 3]) lo++;
        return ramp[lo];
    }

    /** Ellipse shaded like a ball lit from the top-left. */
    public void shadedEllipse(double cx, double cy, double rx, double ry, int[] ramp, boolean noDither) {
        for (int j = (int) (cy - ry) - 1; j <= (int) (cy + ry) + 1; j++)
            for (int i = (int) (cx - rx) - 1; i <= (int) (cx + rx) + 1; i++) {
                double nx = (i - cx) / (rx + 0.35), ny = (j - cy) / (ry + 0.35);
                double d = nx * nx + ny * ny;
                if (d > 1) continue;
                double nz = Math.sqrt(1 - d);
                double light = -0.55 * nx - 0.65 * ny + 0.52 * nz;               // light from top-left, a bit from the front
                light = 0.18 + light * 0.95;
                if (noDither) { int idx = (int) Math.max(0, Math.min(ramp.length - 1, Math.round(light * (ramp.length - 1)))); px(i, j, ramp[idx]); }
                else px(i, j, pick(ramp, light, i, j));
            }
    }

    public void shadedEllipse(double cx, double cy, double rx, double ry, int[] ramp) { shadedEllipse(cx, cy, rx, ry, ramp, false); }

    /** Polygon filled with a gradient: lit on the left/top, dark on the right/bottom. */
    public void shadedPoly(int[] xs, int[] ys, int[] ramp, double ang) {
        int minx = 999, maxx = -999, miny = 999, maxy = -999;
        for (int v : xs) { minx = Math.min(minx, v); maxx = Math.max(maxx, v); }
        for (int v : ys) { miny = Math.min(miny, v); maxy = Math.max(maxy, v); }
        double ca = Math.cos(ang), sa = Math.sin(ang);
        for (int y = miny; y <= maxy; y++) {
            double[] cross = new double[xs.length];
            int n = 0;
            for (int i = 0; i < xs.length; i++) {
                int j = (i + 1) % xs.length;
                double y1 = ys[i], y2 = ys[j];
                if (y1 == y2) continue;
                if ((y >= Math.min(y1, y2) && y < Math.max(y1, y2)) || (y == maxy && y == Math.max(y1, y2)))
                    cross[n++] = xs[i] + (y - y1) * (xs[j] - xs[i]) / (y2 - y1);
            }
            java.util.Arrays.sort(cross, 0, n);
            for (int k = 0; k + 1 < n; k += 2)
                for (int x = (int) Math.round(cross[k]); x <= (int) Math.round(cross[k + 1]); x++) {
                    double u = (x - minx) / (double) Math.max(1, maxx - minx), v = (y - miny) / (double) Math.max(1, maxy - miny);
                    double light = 1.0 - (u * ca + v * sa) * 0.95 - 0.02;
                    px(x, y, pick(ramp, 0.12 + light * 0.84, x, y));
                }
        }
    }

    public void poly(int[] xs, int[] ys, int c) { shadedPoly(xs, ys, new int[] { c, c }, 0.6); }

    public void paste(PixelCanvas o, int ox, int oy) {
        for (int j = 0; j < o.h; j++) for (int i = 0; i < o.w; i++) { int c = o.p[j * o.w + i]; if ((c >>> 24) != 0) px(i + ox, j + oy, c); }
    }

    public PixelCanvas copy() { PixelCanvas n = new PixelCanvas(w, h); System.arraycopy(p, 0, n.p, 0, p.length); return n; }

    /** Dark outline around the whole shape. */
    public void outline(int c) {
        java.util.List<int[]> add = new java.util.ArrayList<>();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++)
            if ((p[y * w + x] >>> 24) == 0 && (solid(x + 1, y) || solid(x - 1, y) || solid(x, y + 1) || solid(x, y - 1))) add.add(new int[] { x, y });
        for (int[] a : add) p[a[1] * w + a[0]] = c;
    }

    /** Outline whose colour is a dark version of the colour next to it (looks softer than pure black). */
    public void selOutline(double darken, int minAlpha) {
        java.util.List<int[]> add = new java.util.ArrayList<>();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            if ((p[y * w + x] >>> 24) != 0) continue;
            int[][] nb = { { x + 1, y }, { x - 1, y }, { x, y + 1 }, { x, y - 1 } };
            for (int[] n : nb) {
                int c = get(n[0], n[1]);
                if ((c >>> 24) > minAlpha) { add.add(new int[] { x, y, mul(alpha(c, 255), darken) }); break; }
            }
        }
        for (int[] a : add) p[a[1] * w + a[0]] = a[2];
    }

    /** Darkens the pixels at the very edge of the shape (inner shading) so forms look rounder. */
    public void rimShade(double f) {
        java.util.List<int[]> edge = new java.util.ArrayList<>();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++)
            if (solid(x, y) && (!solid(x + 1, y) || !solid(x, y + 1))) edge.add(new int[] { x, y });
        for (int[] e : edge) p[e[1] * w + e[0]] = mul(p[e[1] * w + e[0]], f);
    }

    public BufferedImage toImage() {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, w, h, p, 0, w);
        return img;
    }
}

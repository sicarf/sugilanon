package sugilanon.tools;

import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * A tiny PIXEL-ART CANVAS for the art tools: every pixel is either empty or fully solid (hard alpha), shapes have no antialiasing,
 * and shading is done in hard bands from a colour ramp, the way the hand-made packs are painted. Colours are 0xRRGGBB.
 */
public final class Cv {
    public final int w, h;
    public final int[] p;

    public Cv(int w, int h) { this.w = w; this.h = h; p = new int[w * h]; }

    // ------------------------------------------------------------------ colours
    public static int mix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }
    public static int dark(int c, double k) { return mix(c, 0x000000, k); }
    public static int light(int c, double k) { return mix(c, 0xFFFFFF, k); }
    /** n colours blending through the stops (a ramp from light to dark, or top to bottom). */
    public static int[] ramp(int n, int... stops) {
        int[] o = new int[n];
        for (int i = 0; i < n; i++) { double t = n == 1 ? 0 : i / (double) (n - 1) * (stops.length - 1); int k = Math.min(stops.length - 2, (int) t); o[i] = mix(stops[k], stops[k + 1], t - k); }
        return o;
    }
    static final int[][] BAYER = { { 0, 8, 2, 10 }, { 12, 4, 14, 6 }, { 3, 11, 1, 9 }, { 15, 7, 13, 5 } };
    /** Ordered dithering threshold 0..1 for a pixel. */
    public static double bayer(int x, int y) { return (BAYER[y & 3][x & 3] + 0.5) / 16.0; }
    /** Picks between two ramp neighbours with dithering, so a smooth gradient becomes pixel-art stippling. */
    public static int dither(int[] ramp, double t, int x, int y) {
        t = Math.max(0, Math.min(0.9999, t)) * (ramp.length - 1);
        int i = (int) t;
        return t - i > bayer(x, y) ? ramp[i + 1] : ramp[i];
    }

    // ------------------------------------------------------------------ pixels
    public boolean in(int x, int y) { return x >= 0 && y >= 0 && x < w && y < h; }
    public void set(int x, int y, int c) { if (in(x, y)) p[y * w + x] = 0xFF000000 | c; }
    public int get(int x, int y) { return in(x, y) ? p[y * w + x] : 0; }
    public boolean solid(int x, int y) { return in(x, y) && (p[y * w + x] >>> 24) != 0; }
    public void clearPx(int x, int y) { if (in(x, y)) p[y * w + x] = 0; }

    public void rect(int x, int y, int rw, int rh, int c) { for (int j = y; j < y + rh; j++) for (int i = x; i < x + rw; i++) set(i, j, c); }
    public void fillAll(int c) { for (int i = 0; i < p.length; i++) p[i] = 0xFF000000 | c; }

    /** Scanline polygon fill (even-odd). */
    public void poly(int c, int... xy) {
        int n = xy.length / 2, minY = h, maxY = 0;
        for (int i = 0; i < n; i++) { minY = Math.min(minY, xy[i * 2 + 1]); maxY = Math.max(maxY, xy[i * 2 + 1]); }
        for (int y = Math.max(0, minY); y <= Math.min(h - 1, maxY); y++) {
            double[] xs = new double[n]; int k = 0;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n; double y0 = xy[i * 2 + 1], y1 = xy[j * 2 + 1];
                if ((y0 <= y && y1 > y) || (y1 <= y && y0 > y)) xs[k++] = xy[i * 2] + (y - y0) / (y1 - y0) * (xy[j * 2] - xy[i * 2]);
            }
            java.util.Arrays.sort(xs, 0, k);
            for (int i = 0; i + 1 < k; i += 2) for (int x = (int) Math.ceil(xs[i]); x <= (int) Math.floor(xs[i + 1]); x++) set(x, y, c);
        }
    }

    public void ellipse(double cx, double cy, double rx, double ry, int c) {
        for (int y = (int) Math.floor(cy - ry); y <= Math.ceil(cy + ry); y++) for (int x = (int) Math.floor(cx - rx); x <= Math.ceil(cx + rx); x++) {
            double nx = (x + 0.5 - cx) / rx, ny = (y + 0.5 - cy) / ry;
            if (nx * nx + ny * ny <= 1) set(x, y, c);
        }
    }

    /** A ball or blob shaded in hard bands (ramp[0] = lightest). Light comes from (lx, ly) in -1..1 (default: top left). */
    public void blob(double cx, double cy, double rx, double ry, int[] ramp, double lx, double ly) {
        double ln = Math.sqrt(lx * lx + ly * ly + 0.5);
        for (int y = (int) Math.floor(cy - ry); y <= Math.ceil(cy + ry); y++) for (int x = (int) Math.floor(cx - rx); x <= Math.ceil(cx + rx); x++) {
            double nx = (x + 0.5 - cx) / rx, ny = (y + 0.5 - cy) / ry, d = nx * nx + ny * ny;
            if (d > 1) continue;
            double z = Math.sqrt(1 - d), t = (nx * lx + ny * ly + z * 0.7) / ln;
            double k = 1 - Math.max(0, Math.min(1, (t + 0.35) / 1.35));
            set(x, y, ramp[Math.min(ramp.length - 1, (int) (k * ramp.length))]);
        }
    }

    public void line(int x0, int y0, int x1, int y1, int c, int thick) {
        int dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0), sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1, err = dx + dy;
        while (true) {
            for (int i = 0; i < thick; i++) for (int j = 0; j < thick; j++) set(x0 + i - thick / 2, y0 + j - thick / 2, c);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x0 += sx; }
            if (e2 <= dx) { err += dx; y0 += sy; }
        }
    }

    /** A tapering curve (a trunk, root, branch): thickness goes from t0 to t1 along a quadratic bend. */
    public void tube(double x0, double y0, double x1, double y1, double bend, double t0, double t1, int c) {
        int steps = (int) (Math.hypot(x1 - x0, y1 - y0) * 1.5) + 2;
        double nx = -(y1 - y0), ny = x1 - x0, nl = Math.hypot(nx, ny) + 1e-9;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps, bx = x0 + (x1 - x0) * t + nx / nl * bend * Math.sin(t * Math.PI), by = y0 + (y1 - y0) * t + ny / nl * bend * Math.sin(t * Math.PI);
            double th = t0 + (t1 - t0) * t;
            ellipse(bx, by, th / 2, th / 2, c);
        }
    }

    public void paste(Cv o, int ox, int oy) { for (int y = 0; y < o.h; y++) for (int x = 0; x < o.w; x++) if ((o.p[y * o.w + x] >>> 24) != 0) set(ox + x, oy + y, o.p[y * o.w + x]); }
    public Cv copy() { Cv c = new Cv(w, h); System.arraycopy(p, 0, c.p, 0, p.length); return c; }
    public Cv mirrorX() { Cv c = new Cv(w, h); for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) c.p[y * w + (w - 1 - x)] = p[y * w + x]; return c; }

    /** A dark outline of 1 pixel around everything (only on empty pixels that touch a solid one). */
    public void outline(int c) {
        Cv src = copy();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            if (src.solid(x, y)) continue;
            if (src.solid(x + 1, y) || src.solid(x - 1, y) || src.solid(x, y + 1) || src.solid(x, y - 1)) set(x, y, c);
        }
    }

    /** Brighter pixels along the edges that face the light (top and left): gives every shape a rim. */
    public void rim(int c, double amount) {
        Cv src = copy();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            if (!src.solid(x, y)) continue;
            if (!src.solid(x, y - 1) || !src.solid(x - 1, y)) set(x, y, mix(src.get(x, y) & 0xFFFFFF, c, amount));
        }
    }

    // ------------------------------------------------------------------ noise
    static double hash(long n) { n = (n ^ (n >>> 13)) * 0x5bd1e995L; n ^= n >>> 15; return (n & 0xFFFFFF) / (double) 0xFFFFFF; }
    public static double vnoise(double x, long seed) {
        long i = (long) Math.floor(x); double f = x - i, u = f * f * (3 - 2 * f);
        return hash(i * 7919 + seed * 104729) * (1 - u) + hash((i + 1) * 7919 + seed * 104729) * u;
    }
    public static double fbm(double x, long seed) { return vnoise(x, seed) * 0.55 + vnoise(x * 2.1, seed + 1) * 0.3 + vnoise(x * 4.3, seed + 2) * 0.15; }
    public static double noise2(double x, double y, long seed) {
        long ix = (long) Math.floor(x), iy = (long) Math.floor(y); double fx = x - ix, fy = y - iy, ux = fx * fx * (3 - 2 * fx), uy = fy * fy * (3 - 2 * fy);
        double a = hash(ix * 7919 + iy * 104729 + seed * 1299709), b = hash((ix + 1) * 7919 + iy * 104729 + seed * 1299709), c = hash(ix * 7919 + (iy + 1) * 104729 + seed * 1299709), d = hash((ix + 1) * 7919 + (iy + 1) * 104729 + seed * 1299709);
        return (a * (1 - ux) + b * ux) * (1 - uy) + (c * (1 - ux) + d * ux) * uy;
    }

    // ------------------------------------------------------------------ output
    public BufferedImage img(int scale) {
        BufferedImage o = new BufferedImage(w * scale, h * scale, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h * scale; y++) for (int x = 0; x < w * scale; x++) o.setRGB(x, y, p[(y / scale) * w + (x / scale)]);
        return o;
    }
    public static Random rnd(long seed) { return new Random(seed); }
}

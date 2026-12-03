package sugilanon.art;

import sugilanon.enemy.*;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Turns pixel-art text into images.
 * A picture is a list of text rows. '.' = transparent, any other letter = a colour from the palette.
 * A palette is text like "a=1C1018 b=F2C79C c=FF000080"  (letter = RRGGBB, or RRGGBBAA for see-through).
 */
public final class PixelArt {
    private PixelArt() { }

    public static Map<Character, Integer> parsePalette(String palette) {
        Map<Character, Integer> map = new HashMap<>();
        for (String token : palette.trim().split(" ")) {
            if (token.length() < 8) continue;                  // "a=RRGGBB" is 8 characters
            String hex = token.substring(2);
            int rgb = Integer.parseInt(hex.substring(0, 6), 16);
            int alpha = hex.length() >= 8 ? Integer.parseInt(hex.substring(6, 8), 16) : 255;
            map.put(token.charAt(0), (alpha << 24) | rgb);
        }
        return map;
    }

    public static BufferedImage build(String[] rows, String palette) {
        Map<Character, Integer> pal = parsePalette(palette);
        int w = 1;
        for (String r : rows) w = Math.max(w, r.length());
        BufferedImage img = new BufferedImage(w, Math.max(1, rows.length), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                Integer argb = pal.get(rows[y].charAt(x));
                if (argb != null) img.setRGB(x, y, argb);       // '.' and unknown letters stay transparent
            }
        }
        return img;
    }

    private static BufferedImage map(BufferedImage src, java.util.function.IntUnaryOperator f) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++)
            for (int x = 0; x < src.getWidth(); x++) {
                int argb = src.getRGB(x, y);
                if ((argb >>> 24) != 0) out.setRGB(x, y, f.applyAsInt(argb));
            }
        return out;
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    private static int luminance(int argb) {
        return (int) (0.299 * ((argb >> 16) & 255) + 0.587 * ((argb >> 8) & 255) + 0.114 * (argb & 255));
    }

    /** All-white copy (used when an enemy flashes after being hit). */
    public static BufferedImage flash(BufferedImage src) {
        return map(src, argb -> (argb & 0xFF000000) | 0x00FFFFFF);
    }

    /** Dark, cold, lifeless copy (used for the Double Ganger). */
    public static BufferedImage shadow(BufferedImage src) {
        return map(src, argb -> {
            int l = luminance(argb);
            return (argb & 0xFF000000) | (clamp((int) (l * 0.30)) << 16) | (clamp((int) (l * 0.26)) << 8) | clamp((int) (l * 0.38 + 8));
        });
    }

    /** Red-only copy (used for the creatures in the main menu). */
    public static BufferedImage redTint(BufferedImage src) {
        return map(src, argb -> {
            int l = luminance(argb);
            return (argb & 0xFF000000) | (clamp((int) (l * 1.05 + 18)) << 16) | (clamp((int) (l * 0.20)) << 8) | clamp((int) (l * 0.20));
        });
    }

    /** Darker, redder, menacing copy (used for the Tikbalang boss). The pale mane and the bright details stay. */
    public static BufferedImage menace(BufferedImage src) {
        return map(src, argb -> {
            int or = (argb >> 16) & 255, og = (argb >> 8) & 255, ob = argb & 255, l = luminance(argb);
            double dark = l > 190 ? 0.95 : 0.72;                                  // mane keeps its brightness, the body gets darker
            int r = (int) (or * dark + (l > 190 ? 0 : 22));
            int g = (int) (og * dark * (l > 190 ? 0.97 : 0.82));
            int b = (int) (ob * dark * (l > 190 ? 0.97 : 0.84));
            return (argb & 0xFF000000) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
        });
    }

    /** Scarier copy: more contrast, darker, and tinted a little with the monster's colour (the art style stays the same). */
    public static BufferedImage dread(BufferedImage src, int tintRgb, double tintAmount) {
        int tr = (tintRgb >> 16) & 255, tg = (tintRgb >> 8) & 255, tb = tintRgb & 255;
        return map(src, argb -> {
            double r = (((argb >> 16) & 255) - 128) * 1.18 + 128, g = (((argb >> 8) & 255) - 128) * 1.18 + 128, b = ((argb & 255) - 128) * 1.18 + 128;
            r = r * 0.86 * (1 - tintAmount) + tr * tintAmount * (luminance(argb) / 255.0 + 0.25);
            g = g * 0.86 * (1 - tintAmount) + tg * tintAmount * (luminance(argb) / 255.0 + 0.25);
            b = b * 0.86 * (1 - tintAmount) + tb * tintAmount * (luminance(argb) / 255.0 + 0.25);
            return (argb & 0xFF000000) | (clamp((int) r) << 16) | (clamp((int) g) << 8) | clamp((int) b);
        });
    }

    /** Solid one-colour copy of a picture (used for glowing outlines). */
    public static BufferedImage silhouette(BufferedImage src, int rgb) {
        return map(src, argb -> (argb & 0xFF000000) | (rgb & 0xFFFFFF));
    }

    private static int at(BufferedImage img, int x, int y) {
        if (x < 0 || y < 0 || x >= img.getWidth() || y >= img.getHeight()) return 0;
        int c = img.getRGB(x, y);
        return (c >>> 24) == 0 ? 0 : c;
    }

    /** Doubles the size of a picture and smooths the stair-steps (the Scale2x / EPX method). Used for the big Kapre. */
    public static BufferedImage scale2x(BufferedImage src) {
        int w = src.getWidth(), h = src.getHeight();
        BufferedImage out = new BufferedImage(w * 2, h * 2, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int pc = at(src, x, y), a = at(src, x, y - 1), b = at(src, x + 1, y), c = at(src, x - 1, y), d = at(src, x, y + 1);
                int p1 = pc, p2 = pc, p3 = pc, p4 = pc;
                if (c == a && c != d && a != b) p1 = a;
                if (a == b && a != c && b != d) p2 = b;
                if (d == c && d != b && c != a) p3 = c;
                if (b == d && b != a && d != c) p4 = d;
                out.setRGB(x * 2, y * 2, p1);
                out.setRGB(x * 2 + 1, y * 2, p2);
                out.setRGB(x * 2, y * 2 + 1, p3);
                out.setRGB(x * 2 + 1, y * 2 + 1, p4);
            }
        }
        return out;
    }

    /** Triples the size of a picture and smooths the stair-steps (the Scale3x method). Used for the giant Tikbalang boss. */
    public static BufferedImage scale3x(BufferedImage src) {
        int w = src.getWidth(), h = src.getHeight();
        BufferedImage out = new BufferedImage(w * 3, h * 3, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int A = at(src, x - 1, y - 1), B = at(src, x, y - 1), C = at(src, x + 1, y - 1);
                int D = at(src, x - 1, y),     E = at(src, x, y),     F = at(src, x + 1, y);
                int G = at(src, x - 1, y + 1), H = at(src, x, y + 1), I = at(src, x + 1, y + 1);
                int[] p = { E, E, E, E, E, E, E, E, E };
                if (B != H && D != F) {
                    p[0] = D == B ? D : E;
                    p[1] = (D == B && E != C) || (B == F && E != A) ? B : E;
                    p[2] = B == F ? F : E;
                    p[3] = (D == B && E != G) || (D == H && E != A) ? D : E;
                    p[5] = (B == F && E != I) || (H == F && E != C) ? F : E;
                    p[6] = D == H ? D : E;
                    p[7] = (D == H && E != I) || (H == F && E != G) ? H : E;
                    p[8] = H == F ? F : E;
                }
                for (int k = 0; k < 9; k++) out.setRGB(x * 3 + k % 3, y * 3 + k / 3, p[k]);
            }
        }
        return out;
    }

    public static void setPixel(BufferedImage img, int x, int y, int argb) {
        if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight()) img.setRGB(x, y, argb);
    }
}

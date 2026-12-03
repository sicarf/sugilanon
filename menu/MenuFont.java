package sugilanon.menu;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.HashMap;
import java.util.Map;

/**
 * The pixel font of the menus. Every letter is a tiny 5x7 picture, drawn as little squares,
 * so the text looks the same on every computer. Letters are drawn in capitals.
 */
public final class MenuFont {
    public static final int GLYPH_W = 5, GLYPH_H = 7;
    private static final Map<Character, String[]> GLYPHS = new HashMap<>();

    private MenuFont() { }

    private static void def(char c, String... rows) {
        if (rows.length != GLYPH_H) throw new IllegalStateException("MenuFont: glyph '" + c + "' must have 7 rows");
        for (String r : rows) if (r.length() != GLYPH_W) throw new IllegalStateException("MenuFont: glyph '" + c + "' rows must be 5 wide");
        GLYPHS.put(c, rows);
    }

    static {
        def('A', ".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#");
        def('B', "####.", "#...#", "#...#", "####.", "#...#", "#...#", "####.");
        def('C', ".###.", "#...#", "#....", "#....", "#....", "#...#", ".###.");
        def('D', "####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####.");
        def('E', "#####", "#....", "#....", "####.", "#....", "#....", "#####");
        def('F', "#####", "#....", "#....", "####.", "#....", "#....", "#....");
        def('G', ".###.", "#...#", "#....", "#.###", "#...#", "#...#", ".###.");
        def('H', "#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#");
        def('I', "#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####");
        def('J', "..###", "...#.", "...#.", "...#.", "...#.", "#..#.", ".##..");
        def('K', "#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#");
        def('L', "#....", "#....", "#....", "#....", "#....", "#....", "#####");
        def('M', "#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#");
        def('N', "#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#");
        def('O', ".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###.");
        def('P', "####.", "#...#", "#...#", "####.", "#....", "#....", "#....");
        def('Q', ".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#");
        def('R', "####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#");
        def('S', ".####", "#....", "#....", ".###.", "....#", "....#", "####.");
        def('T', "#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#..");
        def('U', "#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###.");
        def('V', "#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#..");
        def('W', "#...#", "#...#", "#...#", "#.#.#", "#.#.#", "##.##", "#...#");
        def('X', "#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#");
        def('Y', "#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#..");
        def('Z', "#####", "....#", "...#.", "..#..", ".#...", "#....", "#####");
        def('0', ".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###.");
        def('1', "..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###.");
        def('2', ".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####");
        def('3', "####.", "....#", "....#", ".###.", "....#", "....#", "####.");
        def('4', "...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#.");
        def('5', "#####", "#....", "####.", "....#", "....#", "#...#", ".###.");
        def('6', ".###.", "#....", "#....", "####.", "#...#", "#...#", ".###.");
        def('7', "#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#...");
        def('8', ".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###.");
        def('9', ".###.", "#...#", "#...#", ".####", "....#", "....#", ".###.");
        def(' ', ".....", ".....", ".....", ".....", ".....", ".....", ".....");
        def('.', ".....", ".....", ".....", ".....", ".....", ".....", "..#..");
        def(',', ".....", ".....", ".....", ".....", ".....", "..#..", ".#...");
        def(':', ".....", "..#..", ".....", ".....", ".....", "..#..", ".....");
        def('-', ".....", ".....", ".....", ".###.", ".....", ".....", ".....");
        def('!', "..#..", "..#..", "..#..", "..#..", "..#..", ".....", "..#..");
        def('?', ".###.", "#...#", "....#", "...#.", "..#..", ".....", "..#..");
        def('\'', "..#..", "..#..", ".....", ".....", ".....", ".....", ".....");
        def('/', "....#", "....#", "...#.", "..#..", ".#...", "#....", "#....");
        def('+', ".....", "..#..", "..#..", "#####", "..#..", "..#..", ".....");
        def('>', "#....", ".#...", "..#..", "...#.", "..#..", ".#...", "#....");
        def('<', "....#", "...#.", "..#..", ".#...", "..#..", "...#.", "....#");
        def('_', ".....", ".....", ".....", ".....", ".....", ".....", "#####");
        def('(', "..#..", ".#...", "#....", "#....", "#....", ".#...", "..#..");
        def(')', "..#..", "...#.", "....#", "....#", "....#", "...#.", "..#..");
        def('=', ".....", ".....", "#####", ".....", "#####", ".....", ".....");
    }

    /** The 7 rows of a letter (unknown characters become a question mark). */
    public static String[] glyph(char c) {
        String[] g = GLYPHS.get(Character.toUpperCase(c));
        return g != null ? g : GLYPHS.get('?');
    }

    /** Width of a text in game units. ps = size of one little square, spacing = extra squares between letters. */
    public static double width(String text, double ps, double spacing) {
        if (text.isEmpty()) return 0;
        return text.length() * (GLYPH_W + spacing) * ps - spacing * ps;
    }

    public static void draw(Graphics2D g, String text, double x, double y, double ps, Color color, double spacing) {
        g.setColor(color);
        double cx = x;
        for (int i = 0; i < text.length(); i++) {
            String[] rows = glyph(text.charAt(i));
            for (int r = 0; r < GLYPH_H; r++) {
                int c = 0;
                while (c < GLYPH_W) {
                    if (rows[r].charAt(c) != '#') { c++; continue; }
                    int start = c;
                    while (c < GLYPH_W && rows[r].charAt(c) == '#') c++;
                    g.fill(new Rectangle2D.Double(cx + start * ps, y + r * ps, (c - start) * ps, ps));
                }
            }
            cx += (GLYPH_W + spacing) * ps;
        }
    }

    public static void drawShadow(Graphics2D g, String text, double x, double y, double ps, Color color, Color shadow, double spacing) {
        draw(g, text, x + ps * 0.8, y + ps * 0.8, ps, shadow, spacing);
        draw(g, text, x, y, ps, color, spacing);
    }

    public static void drawCentered(Graphics2D g, String text, double cx, double y, double ps, Color color, Color shadow, double spacing) {
        drawShadow(g, text, cx - width(text, ps, spacing) / 2, y, ps, color, shadow, spacing);
    }
}

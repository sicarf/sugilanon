package sugilanon.menu;

/**
 * The picture behind every menu: the frozen cave looking out over the silent pine forest (see {@link MenuCave}).
 */
public final class MenuBackground {
    private MenuBackground() { }

    public static void draw(java.awt.Graphics2D g, long tick) {
        TitleArt art = TitleArt.get();                                       // the moonlit balete of the title pack, or the old cave if the pack is missing
        if (art != null) {
            art.drawBackground(g, tick);
            g.setColor(new java.awt.Color(2, 8, 12, 105));                      // the other screens (options, hero, credits ...) sit on a darker picture so their words stay clear
            g.fillRect(0, 0, 320, 180);
        } else MenuCave.draw(g, tick);
    }

    public static void draw(java.awt.Graphics2D g, long tick, boolean unused) { draw(g, tick); }
}

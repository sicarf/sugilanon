package sugilanon.world;

import sugilanon.scenery.*;
import sugilanon.enemy.*;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * A tile map parsed from ASCII art ('#' = solid, any other letter = a spawn point), plus its scenery.
 * The slow-changing scenery is painted once (see Scenery) and the animated parts every frame (see SceneryEffects).
 */
public class Level {
    public static final int TILE = 16;

    /** A spawn marker found in the ASCII map. */
    public static class Spawn {
        private final char type;
        private final int col, row;
        public Spawn(char type, int col, int row) { this.type = type; this.col = col; this.row = row; }
        public char getType() { return type; }
        public int getCol() { return col; }
        public int getRow() { return row; }
    }

    private final int number;
    private final String name;
    private final int cols, rows;
    private final boolean[][] solid;
    private final List<Spawn> spawns = new ArrayList<>();
    private final List<double[]> groundFires = new ArrayList<>();      // bonfires of the last area (x, y)

    // painted layers (made once)
    private BufferedImage skyImg, mount0Img, mount1Img, propsImg, terrainImg, nearImg;
    private String envPack;                                        // the art pack of this area (null = the old painted scenery)
    private double treeX, treeY;
    private boolean[] avoidCols;
    private int mountY0, propsY0;
    private List<double[]> propFires = new ArrayList<>();

    public Level(int number, String name, String[] map) {
        this.number = number;
        this.name = name;
        this.rows = map.length;
        int max = 0;
        for (String r : map) max = Math.max(max, r.length());
        this.cols = max;
        this.solid = new boolean[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                char ch = c < map[r].length() ? map[r].charAt(c) : '.';
                if (ch == '#') solid[r][c] = true;
                else if (ch != '.') spawns.add(new Spawn(ch, c, r));
            }
        }
        if (Theme.forLevel(number).getIndex() == 5) placeFires();
        else if (Theme.forLevel(number).getIndex() == 6) placeBraziers();
    }

    public int getNumber() { return number; }
    public String getName() { return name; }
    public int getWidthPx() { return cols * TILE; }
    public int getHeightPx() { return rows * TILE; }
    public List<Spawn> getSpawns() { return spawns; }
    public Theme getTheme() { return Theme.forLevel(number); }
    /** Where the bonfires burn (only in the blood-moon area): each entry is {x, y}. */
    public List<double[]> getGroundFires() { return groundFires; }

    /** Bonfires along the floor, never close to Bokbok's start, the dwende or the portal. */
    private void placeFires() {
        int floor = rows - 1;
        for (int c = 6; c < cols - 6; c += 6) {
            if (!solid[floor][c] || solid[floor - 1][c]) continue;
            if (Scenery.hash(c, 7, 9) % 3 == 0) continue;
            boolean nearImportant = false;
            for (Spawn s : spawns) if ((s.type == 'P' || s.type == 'W' || s.type == 'O') && Math.abs(s.col - c) < 4) nearImportant = true;
            if (!nearImportant) groundFires.add(new double[] { c * TILE + 8, floor * TILE });
        }
    }

    /** Standing braziers that light the Tikbalang arena (spread across the floor). */
    private void placeBraziers() {
        int floor = rows - 1;
        for (int c : new int[] { 10, 16, 21 }) {
            if (c < cols && solid[floor][c] && !solid[floor - 1][c]) groundFires.add(new double[] { c * TILE + 8, floor * TILE });
        }
    }

    // ------------------------------------------------------------ the map
    public boolean isSolid(int col, int row) {
        if (col < 0 || col >= cols) return true;      // invisible side walls
        if (row < 0 || row >= rows) return false;     // open sky / pit
        return solid[row][col];
    }

    public boolean collides(double x, double y, double w, double h) {
        int c0 = (int) Math.floor(x / TILE);
        int c1 = (int) Math.floor((x + w - 0.001) / TILE);
        int r0 = (int) Math.floor(y / TILE);
        int r1 = (int) Math.floor((y + h - 0.001) / TILE);
        for (int r = r0; r <= r1; r++)
            for (int c = c0; c <= c1; c++)
                if (isSolid(c, r)) return true;
        return false;
    }

    /**
     * ALGORITHM: Bresenham's line walk over the tile grid.
     * Returns false if a solid tile lies between the two points (enemies can't see through walls).
     */
    public boolean hasLineOfSight(double x0, double y0, double x1, double y1) {
        int c0 = (int) Math.floor(x0 / TILE), r0 = (int) Math.floor(y0 / TILE);
        int c1 = (int) Math.floor(x1 / TILE), r1 = (int) Math.floor(y1 / TILE);
        int dc = Math.abs(c1 - c0), dr = Math.abs(r1 - r0);
        int sc = c0 < c1 ? 1 : -1, sr = r0 < r1 ? 1 : -1;
        int err = dc - dr;
        int c = c0, r = r0;
        while (true) {
            if (isSolid(c, r) && !(c == c0 && r == r0)) return false;
            if (c == c1 && r == r1) return true;
            int e2 = 2 * err;
            if (e2 > -dr) { err -= dr; c += sc; }
            if (e2 < dc) { err += dc; r += sr; }
        }
    }

    // ------------------------------------------------------------ the scenery
    private BufferedImage layer(int wUnits, int hUnits, boolean opaque) {
        return new BufferedImage(wUnits * 4, hUnits * 4, opaque ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB);
    }

    /** Paints all the slow-changing scenery once (sky, hills, trees, terrain). Called when the level loads. */
    public void prepare(int vw, int vh) {
        if (skyImg != null) return;
        int th = getTheme().getIndex();
        String pack = sugilanon.scenery.EnvArt.packFor(number);
        if (sugilanon.scenery.EnvArt.available(pack)) { prepareEnv(pack); return; }
        skyImg = layer(vw + 8, vh + 8, true);
        Graphics2D g = skyImg.createGraphics();
        g.scale(4, 4); g.translate(4, 4);
        Scenery.paintSky(g, th, vw, vh);
        g.dispose();

        mountY0 = th == 2 ? 20 : 48;                                  // hills only cover the lower part of the screen
        int m0 = (int) (cols * TILE * 0.06) + vw + 24, m1 = (int) (cols * TILE * 0.13) + vw + 24;
        mount0Img = layer(m0, vh - mountY0, false);
        g = mount0Img.createGraphics(); g.scale(4, 4); g.translate(0, -mountY0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Scenery.paintHills(g, th, 0, m0, vh); g.dispose();
        mount1Img = layer(m1, vh - mountY0, false);
        g = mount1Img.createGraphics(); g.scale(4, 4); g.translate(0, -mountY0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Scenery.paintHills(g, th, 1, m1, vh); g.dispose();

        int pw = (int) (cols * TILE * 0.33) + vw + 120;
        propsY0 = (th == 5 || th <= 1) ? 0 : 36;
        propsImg = layer(pw, vh - propsY0, false);
        g = propsImg.createGraphics(); g.scale(4, 4); g.translate(0, -propsY0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        propFires = Scenery.paintProps(g, th, pw);
        g.dispose();

        terrainImg = layer(cols * TILE + 8, rows * TILE + 12, false);
        g = terrainImg.createGraphics(); g.scale(4, 4); g.translate(4, 4);
        Scenery.paintTiles(g, th, solid, cols, rows);
        g.dispose();
    }

    private void prepareEnv(String pack) {
        envPack = pack;
        skyImg = sugilanon.scenery.EnvArt.farImage(pack);
        mount0Img = sugilanon.scenery.EnvArt.strip(pack, "mid");
        nearImg = sugilanon.scenery.EnvArt.img(pack + "/bg/near.png");
        propsImg = mount1Img = null;
        avoidCols = new boolean[cols];
        for (Spawn sp : spawns) {                                                                 // nothing grows on the places where something happens
            if ("PWOKYS^".indexOf(sp.getType()) >= 0 || (Character.isLetter(sp.getType()) && sp.getType() != 'R')) for (int c = sp.getCol() - 1; c <= sp.getCol() + 1; c++) if (c >= 0 && c < cols) avoidCols[c] = true;
        }
        terrainImg = layer(cols * TILE + 8, rows * TILE + 12, false);
        Graphics2D g = terrainImg.createGraphics(); g.scale(4, 4); g.translate(4, 4);
        sugilanon.scenery.EnvArt.paintTerrain(g, pack, solid, cols, rows, avoidCols);
        g.dispose();
        // the landmark stands behind the boss, or else on a stretch of FLAT ground just before the portal (never hanging over a pit)
        Spawn at = null;
        for (Spawn sp : spawns) if (sp.getType() == 'K') at = sp;
        boolean boss = at != null;
        if (at == null) for (Spawn sp : spawns) if (sp.getType() == 'O') at = sp;
        treeX = cols * TILE * 0.6; treeY = (rows - 1) * TILE;
        if (boss) {
            treeX = at.getCol() * TILE + 6;
            for (int r = at.getRow(); r < rows; r++) if (solid[r][Math.min(cols - 1, at.getCol())]) { treeY = r * TILE; break; }
        } else if (at != null) {
            BufferedImage t = sugilanon.scenery.EnvArt.img(pack + "/tree.png");
            int wc = t == null ? 4 : (int) Math.ceil(t.getWidth() / 4.0 / TILE);
            double pref = at.getCol() - wc / 2.0 - 2;
            double best = 1e9;
            for (int start = 0; start + wc <= cols; start++) {
                int top = groundTop(start, at.getRow());
                boolean flat = top >= 0;
                for (int c = start; c < start + wc && flat; c++) flat = groundTop(c, at.getRow()) == top && !avoidCols[c];
                if (!flat) continue;
                double d = Math.abs(start + wc / 2.0 - pref);
                if (d < best) { best = d; treeX = (start + wc / 2.0) * TILE; treeY = top * TILE; }
            }
        }
    }

    /** The row of the first solid tile at or below fromRow in a column, or -1. */
    private int groundTop(int c, int fromRow) {
        for (int r = Math.max(0, fromRow); r < rows; r++) if (solid[r][c]) return r;
        return -1;
    }

    /** True if this area is painted from an art pack (which brings its own foreground and drifting particles). */
    public boolean usesEnvArt() { return envPack != null; }

    /** Copies part of a painted image: source x offset in game units, destination x 0..destW, rows y0..vh. */
    private static void blit(Graphics2D g, BufferedImage img, double srcX, int destX, int destW, int y0, int vh) {
        int sx = (int) Math.max(0, Math.min(img.getWidth() - destW * 4, Math.round(srcX * 4)));
        g.drawImage(img, destX, y0, destX + destW, vh, sx, 0, sx + destW * 4, img.getHeight(), null);
    }

    public void draw(Graphics2D g, int camX, int viewW, int viewH, long t) {
        prepare(viewW, viewH);
        int th = getTheme().getIndex();
        if (envPack != null) { drawEnv(g, camX, viewW, viewH, t); return; }
        g.drawImage(skyImg, -4, -4, viewW + 4, viewH + 4, 0, 0, skyImg.getWidth(), skyImg.getHeight(), null);
        SceneryEffects.drawSkyLife(g, th, camX, viewW, viewH, t);
        blit(g, mount0Img, camX * 0.06, -2, viewW + 4, mountY0, viewH);
        blit(g, mount1Img, camX * 0.13, -2, viewW + 4, mountY0, viewH);
        blit(g, propsImg, camX * 0.33, -2, viewW + 4, propsY0, viewH);
        SceneryEffects.drawMidLife(g, th, camX, viewW, viewH, t, propFires);
        SceneryEffects.drawFog(g, th, viewW, t);
        // terrain: the image has a 4-unit margin on the left/top
        int sx = Math.max(0, Math.min(terrainImg.getWidth() - (viewW + 2) * 4, (camX + 4) * 4));
        g.drawImage(terrainImg, 0, -4, viewW + 2, rows * TILE + 8, sx, 0, sx + (viewW + 2) * 4, terrainImg.getHeight(), null);
        SceneryEffects.drawGroundLife(g, th, camX, viewW, t, groundFires);
    }

    private void drawEnv(Graphics2D g, int camX, int viewW, int viewH, long t) {
        sugilanon.scenery.EnvArt.drawFar(g, skyImg, camX, cols * TILE - viewW, viewW, viewH);   // sky or cave depths: pans once across from one end of the area to the other
        sugilanon.scenery.EnvArt.drawStrip(g, mount0Img, camX * 0.4, viewW, viewH);            // the middle layer (trees, stalagmites, ruins)
        int thIdx = getTheme().getIndex();
        if (thIdx == 4 || thIdx == 6) SceneryEffects.drawFog(g, thIdx, viewW, t);             // creeping fog in the graveyard and the lair
        sugilanon.scenery.EnvArt.drawLandmark(g, envPack, camX, treeX, treeY);
        int sx = Math.max(0, Math.min(terrainImg.getWidth() - (viewW + 2) * 4, (camX + 4) * 4));
        g.drawImage(terrainImg, 0, -4, viewW + 2, rows * TILE + 8, sx, 0, sx + (viewW + 2) * 4, terrainImg.getHeight(), null);
        SceneryEffects.drawGroundLife(g, getTheme().getIndex(), camX, viewW, t, groundFires);
        sugilanon.scenery.EnvArt.drawParticles(g, envPack, camX, viewW, viewH, t);
        sugilanon.scenery.Atmosphere.draw(g, envPack, camX, viewW, viewH, t);
    }

    /** Drawn after everything else: leaves, branches or stalactites in the corners of the screen. */
    public void drawForeground(Graphics2D g, int viewW, int viewH, double camX) {
        if (envPack == null) return;
        sugilanon.scenery.EnvArt.drawForeground(g, nearImg, viewW, viewH);
        sugilanon.scenery.Foreground.draw(g, envPack, camX, viewW, viewH);
    }
}

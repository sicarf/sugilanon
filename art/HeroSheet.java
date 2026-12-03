package sugilanon.art;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import javax.imageio.ImageIO;

/**
 * The hand-made 64x64 sprite sheet of one hero (8 pictures per row) and where each move lives inside it.
 * BOKBOK and APOL are the two heroes. If a sheet file cannot be found the game falls back to the painted hero (HeroArt).
 * Every picture faces RIGHT; the feet touch row {@code feetRow} of the 64x64 cell.
 *
 * To add or change a hero: put the PNG in art/<name>/ and add one line below with the frame numbers of each move.
 */
public final class HeroSheet {
    public static final int SIZE = 64, COLUMNS = 8;
    /** How much bigger the hero is drawn in the game (1.0 = the picture as it is, 1.5 = half again as big). */
    public static final double GAME_SCALE = 1.5;
    /** Length of one sword swing in game frames: ready (2) - raise (3) - strike (4) - follow through (7). */
    public static final int SWING_FRAMES = 16;

    //                                      file                              frames  idle  walk  jump  attack hurt  death feet
    public static final HeroSheet BOKBOK = new HeroSheet("/sugilanon/art/bokbok/BokbokSheet.png", 24, 0, 4, 4, 4, 8, 4, 12, 4, 16, 4, 20, 4, 57);
    public static final HeroSheet APOL   = new HeroSheet("/sugilanon/art/apol/ApolSheet.png",      23, 0, 4, 4, 4, 8, 5, 13, 4, 17, 2, 19, 4, 58);

    private final String file;
    private final int frames, feetRow;
    private final int idle, idleN, walk, walkN, jump, jumpN, attack, attackN, hurt, hurtN, death, deathN;
    private Sprite sprite;
    private boolean tried;

    private HeroSheet(String file, int frames, int idle, int idleN, int walk, int walkN, int jump, int jumpN,
                      int attack, int attackN, int hurt, int hurtN, int death, int deathN, int feetRow) {
        this.file = file; this.frames = frames;
        this.idle = idle; this.idleN = idleN; this.walk = walk; this.walkN = walkN; this.jump = jump; this.jumpN = jumpN;
        this.attack = attack; this.attackN = attackN; this.hurt = hurt; this.hurtN = hurtN; this.death = death; this.deathN = deathN;
        this.feetRow = feetRow;
    }

    public int getFeetRow() { return feetRow; }
    public int getIdle() { return idle; }
    public int getWalk() { return walk; }
    public int getJump() { return jump; }
    public int getAttack() { return attack; }
    public int getHurt() { return hurt; }
    public int getDeath() { return death; }
    public int getJumpCount() { return jumpN; }
    public int getAttackCount() { return attackN; }
    public int getHurtCount() { return hurtN; }
    public int getDeathCount() { return deathN; }

    /** The cut-up sprite, or null if the sheet file is missing or has the wrong size. Loaded once. */
    public synchronized Sprite getSprite() {
        if (!tried) { tried = true; sprite = load(); }
        return sprite;
    }

    private Sprite load() {
        try (InputStream in = HeroSheet.class.getResourceAsStream(file)) {
            if (in == null) return null;
            BufferedImage sheet = ImageIO.read(in);
            if (sheet == null || sheet.getWidth() < COLUMNS * SIZE || sheet.getHeight() < ((frames + COLUMNS - 1) / COLUMNS) * SIZE) return null;
            BufferedImage[] out = new BufferedImage[frames];
            for (int i = 0; i < frames; i++) {
                BufferedImage cell = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = cell.createGraphics();
                g.drawImage(sheet, -(i % COLUMNS) * SIZE, -(i / COLUMNS) * SIZE, null);
                g.dispose();
                out[i] = cell;
            }
            return new Sprite(out);
        } catch (Exception e) {
            return null;
        }
    }

    /** Picture number for what the hero is doing right now. */
    public int pose(boolean alive, int deathTick, int knock, int slash, boolean onGround, int airTick, double vy,
                    int landTick, int dash, double vx, int anim, int idleTick) {
        if (!alive) return death + Math.min(deathN - 1, deathTick / 7);
        if (knock > 0) return hurt + Math.min(hurtN - 1, (8 - knock) * hurtN / 8);
        if (slash > 0) {
            int t = SWING_FRAMES - slash;
            return attack + Math.min(attackN - 1, t < 2 ? 0 : t < 5 ? 1 : t < 9 ? 2 : 3);        // quick wind-up, slower follow through
        }
        if (!onGround) {
            if (airTick < 4 && vy < 0) return jump;                                    // take-off
            if (jumpN >= 5) return jump + (vy < -1.6 ? 1 : vy < 0.8 ? 2 : 3);          // rise, apex, fall
            return jump + (vy < 0.8 ? 1 : 2);                                          // rise, fall
        }
        if (landTick > 0) return jump + jumpN - 1;                                     // landing crouch
        if (dash > 0) return walk + 2;                                                 // dash = long stride
        if (Math.abs(vx) > 0.05) return walk + (anim / 5) % walkN;
        return idle + (idleTick / 9) % idleN;
    }
}

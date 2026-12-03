package sugilanon.art;

import sugilanon.core.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * OPTIONAL TOOL: run this class (Run As > Java Application) to save every picture of the game
 * as a normal PNG file called  sugilanon_sprites.png  in your project folder.
 */
public final class SpriteSheetExporter {
    private SpriteSheetExporter() { }

    private static int drawStrip(Graphics2D g, Sprite s, int x, int y) {
        for (int f = 0; f < s.getFrameCount(); f++) {
            g.drawImage(s.getFrame(f), x, y, null);
            x += s.getWidth() + 2;
        }
        return x;
    }

    public static void main(String[] args) throws Exception {
        Sprite[] monsters = { SpriteBank.aswang(), SpriteBank.ghost(), SpriteBank.manananggal(), SpriteBank.tikbalang(), SpriteBank.tiktik() };
        Sprite[] small = { SpriteBank.boar(), SpriteBank.dummy(), SpriteBank.dwende(), SpriteBank.hpPotion(), SpriteBank.manaPotion(),
                SpriteBank.xpOrb(), SpriteBank.holyWater(), SpriteBank.garlic(), SpriteBank.slashWave() };
        int width = 16 * 66 + 8;
        int height = 6 * 66 + 5 * 66 + 4 * 196 + 140 + 20;
        BufferedImage sheet = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(40, 24, 44));
        g.fillRect(0, 0, width, height);

        int y = 4;
        for (int gi = 0; gi < 2; gi++) {                              // boy tiers, then girl tiers (6 outfits, 8 poses each)
            Gender gender = Gender.values()[gi];
            for (int tier = 0; tier < 3; tier++) {
                drawStrip(g, SpriteBank.player(gender, tier * 2), 4, y);
                drawStrip(g, SpriteBank.player(gender, tier * 2 + 1), 4 + 8 * 66, y);
                y += 66;
            }
        }
        y += 8;
        for (Sprite s : monsters) { drawStrip(g, s, 4, y); y += 66; }   // 16 frames each
        y += 8;
        Sprite kapre = SpriteBank.kapre();                              // the boss: two rows of 8 big frames
        for (int row = 0; row < 2; row++) {
            for (int f = 0; f < 8; f++) g.drawImage(kapre.getFrame(row * 8 + f), 4 + f * 196, y, null);
            y += 196;
        }
        y += 8;
        Sprite boss = SpriteBank.tikbalangBoss();                       // the Tikbalang boss: 3x size, two rows of 8 frames
        for (int row = 0; row < 2; row++) {
            for (int f = 0; f < 8; f++) g.drawImage(boss.getFrame(row * 8 + f), 4 + f * 196, y, null);
            y += 196;
        }
        y += 8;
        int x = 4;
        for (Sprite s : small) x = drawStrip(g, s, x, y) + 8;
        g.dispose();
        File out = new File("sugilanon_sprites.png");
        ImageIO.write(sheet, "png", out);
        System.out.println("Saved " + out.getAbsolutePath());
    }
}

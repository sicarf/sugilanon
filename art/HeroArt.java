package sugilanon.art;

/**
 * Paints the hero (boy or girl) at 64x64 pixels. The outfit (tier 0-5) grows more adventurous with every level.
 * Frames: 0-1 idle, 2-5 walking, 6 jump, 7 fall.  The picture faces RIGHT.
 */
public final class HeroArt {
    public static final int SIZE = 64, FRAMES = 8;
    private static final int OUT = PixelCanvas.hex("160e18");

    private static final String[] SHIRT = { "efe6d0", "efe6d0", "e0d4b4", "46567e", "3e4b6c", "384460" };
    private static final String[] PANTS = { "4468b8", "4468b8", "5c7058", "4e6052", "48544c", "404a44" };
    private static final String[] SKIRT = { "cc3a60", "aa3050", "80583a", "625a3c", "50443a", "443a30" };
    private static final String[] BOOT  = { "a06e44", "74502e", "74502e", "54382a", "44301f", "3e2a20" };
    private static final String[] CAPE  = { "", "", "", "2e7a5c", "ae2a3a", "b82c40" };

    // frame tables
    private static final int[] BOB = { 0, 1, 0, -1, 0, -1, 0, 0 };
    private static final int[] FLUTTER = { 0, 1, 2, 0, 2, 0, 3, -2 };
    private static final double[][] FAR_FOOT  = { { 26, 62 }, { 26, 62 }, { 19, 62 }, { 29, 57 }, { 42, 62 }, { 36, 62 }, { 23, 54 }, { 20, 60 } };
    private static final double[][] NEAR_FOOT = { { 37, 62 }, { 37, 62 }, { 43, 62 }, { 35, 62 }, { 21, 62 }, { 31, 56 }, { 42, 52 }, { 44, 58 } };
    private static final double[][] FAR_HAND  = { { 21, 47 }, { 21, 48 }, { 46, 44 }, { 37, 46 }, { 21, 46 }, { 30, 46 }, { 17, 30 }, { 15, 36 } };
    private static final double[][] NEAR_HAND = { { 43, 47 }, { 43, 48 }, { 26, 46 }, { 31, 47 }, { 46, 44 }, { 38, 47 }, { 46, 28 }, { 48, 34 } };

    private HeroArt() { }

    public static PixelCanvas draw(boolean girl, int tier, int frame) {
        tier = Math.max(0, Math.min(5, tier));
        frame = Math.floorMod(frame, FRAMES);
        PixelCanvas c = new PixelCanvas(SIZE, SIZE);
        int bob = BOB[frame], fl = FLUTTER[frame];
        int[] skin = PixelCanvas.ramp(PixelCanvas.hex("f4c9a0"));
        int[] hair = PixelCanvas.ramp(PixelCanvas.hex("322840"));
        int[] shirt = PixelCanvas.ramp(PixelCanvas.hex(SHIRT[tier]));
        boolean bareLegs = girl && tier == 0;
        int[] pants = PixelCanvas.ramp(PixelCanvas.hex(bareLegs ? "f4c9a0" : PANTS[tier]));
        int[] boot = PixelCanvas.ramp(PixelCanvas.hex(BOOT[tier]));
        int[] leather = PixelCanvas.ramp(PixelCanvas.hex("8a5a34"));
        int[] steel = PixelCanvas.ramp(PixelCanvas.hex("9aa6bc"));
        int[] gold = PixelCanvas.ramp(PixelCanvas.hex("f2c444"));
        int[] red = PixelCanvas.ramp(PixelCanvas.hex("d0303c"));
        int[] white = PixelCanvas.ramp(PixelCanvas.hex("f6f6fa"));
        double[] fh = FAR_HAND[frame], nh = NEAR_HAND[frame];

        // ---------- cape (behind everything)
        if (tier >= 3) {
            int[] cape = PixelCanvas.ramp(PixelCanvas.hex(CAPE[tier]));
            int len = tier == 3 ? 52 : tier == 4 ? 58 : 62;
            int sway = new int[] { -2, -4, -7, -3, -7, -3, -9, -10 }[frame];
            c.shadedPoly(new int[] { 22, 31, 33 + sway / 2, 14 + sway, 10 + sway }, new int[] { 32 + bob, 32 + bob, len - 4, len, len - 6 }, cape, 0.5);
            if (tier == 5) { c.line(14 + sway, len, 33 + sway / 2, len - 4, PixelCanvas.hex("f2c444"), 2); }
        }
        // ---------- long hair behind (girl)
        if (girl) {
            int[] hx = { 12, 22, 23, 15, 11, 18, 27 };
            int[] hy = { 16, 9, 34 + bob, 48 + bob, 56 + bob + fl / 2, 58 + bob, 40 + bob };
            c.shadedPoly(hx, hy, hair, 0.9);
        }
        // ---------- far arm
        arm(c, 24, 35 + bob, fh[0], fh[1] + bob, shirt, skin, leather, gold, tier, true);
        // ---------- satchel on the back hip
        if (tier >= 2) {
            c.shadedPoly(new int[] { 13, 23, 23, 13 }, new int[] { 42 + bob, 42 + bob, 56 + bob, 56 + bob }, leather, 0.7);
            c.rect(13, 42 + bob, 10, 3, leather[1]);
            c.rect(17, 45 + bob, 3, 3, gold[3]);
        }
        // ---------- legs (far then near)
        leg(c, 28, 49 + bob, FAR_FOOT[frame], pants, boot, steel, gold, tier, false);
        leg(c, 35, 49 + bob, NEAR_FOOT[frame], pants, boot, steel, gold, tier, true);
        // ---------- torso
        c.shadedPoly(new int[] { 23, 41, 40, 24 }, new int[] { 31 + bob, 31 + bob, 49 + bob, 49 + bob }, shirt, 0.45);
        c.line(26, 36 + bob, 27, 46 + bob, shirt[1], 1);
        c.line(34, 38 + bob, 33, 47 + bob, shirt[1], 1);
        if (girl) {                                                      // skirt
            int[] skirt = PixelCanvas.ramp(PixelCanvas.hex(SKIRT[tier]));
            c.shadedPoly(new int[] { 23, 41, 46, 18 }, new int[] { 45 + bob, 45 + bob, 57, 57 }, skirt, 0.55);
            for (int x = 20; x <= 44; x += 4) { c.rect(x, 56, 3, 2, skirt[1]); c.px(x + 1, 58, skirt[0]); }
            for (int x = 24; x <= 40; x += 5) c.line(x, 47 + bob, x + (x - 31) / 3, 56, skirt[1], 1);
            if (tier >= 3) c.line(18, 56, 46, 56, tier == 5 ? gold[3] : skirt[0], 1);
        }
        // ---------- vest and straps
        if (tier >= 2) {
            c.shadedPoly(new int[] { 23, 29, 29, 24 }, new int[] { 32 + bob, 32 + bob, 48 + bob, 48 + bob }, leather, 0.4);
            c.shadedPoly(new int[] { 35, 41, 40, 35 }, new int[] { 32 + bob, 32 + bob, 48 + bob, 48 + bob }, leather, 0.4);
            c.line(25, 33 + bob, 39, 47 + bob, leather[0], 2);
            c.px(30, 40 + bob, gold[4]); c.px(34, 44 + bob, gold[4]);
        }
        // ---------- belt
        if (tier >= 1) {
            c.rect(24, 46 + bob, 16, 3, leather[2]); c.rect(24, 46 + bob, 16, 1, leather[3]);
            c.rect(30, 46 + bob, 4, 3, gold[3]); c.rect(31, 47 + bob, 2, 1, gold[1]);
        }
        // ---------- dagger on the hip
        if (tier >= 4) {
            c.rect(38, 48 + bob, 3, 8, leather[0]); c.rect(38, 47 + bob, 3, 2, gold[3]); c.rect(39, 56 + bob, 1, 3, steel[3]);
        }
        // ---------- scarf
        if (tier >= 1) {
            int[] sx = { 22, 41, 40, 23 }, sy = { 30 + bob, 30 + bob, 36 + bob, 36 + bob };
            c.shadedPoly(sx, sy, red, 0.6);
            c.shadedPoly(new int[] { 22, 17, 11 - fl, 14 - fl, 21 }, new int[] { 31 + bob, 34 + bob, 40 + bob + fl, 44 + bob + fl, 38 + bob }, red, 0.6);
            c.line(24, 35 + bob, 39, 35 + bob, red[1], 1);
        }
        // ---------- near arm
        arm(c, 39, 35 + bob, nh[0], nh[1] + bob, shirt, skin, leather, gold, tier, false);
        // ---------- pauldron (front shoulder) and amulet
        if (tier >= 4) {
            c.shadedEllipse(40, 34 + bob, 6.5, 5.5, steel);
            c.line(34, 36 + bob, 46, 36 + bob, steel[0], 1);
            if (tier == 5) { c.line(34, 31 + bob, 45, 33 + bob, gold[3], 1); }
            c.px(41, 33 + bob, steel[4]);
        }
        if (tier >= 5) {
            c.ellipse(32, 41 + bob, 4.2, 4.2, PixelCanvas.alpha(PixelCanvas.hex("60e8ff"), 90));
            c.shadedEllipse(32, 41 + bob, 2.4, 2.8, PixelCanvas.ramp(PixelCanvas.hex("3ad0f0")));
            c.px(31, 40 + bob, PixelCanvas.hex("ffffff")); c.px(32, 40 + bob, PixelCanvas.hex("d8ffff"));
        }
        // ---------- head
        head(c, girl, tier, bob, fl, skin, hair, red, white, gold);
        c.rimShade(0.78);
        c.selOutline(0.30, 60);
        return c;
    }

    // ---------------------------------------------------------------- parts
    private static void arm(PixelCanvas c, double sx, double sy, double hx, double hy, int[] shirt, int[] skin,
                            int[] leather, int[] gold, int tier, boolean far) {
        double ex = (sx + hx) / 2 - 1.5, ey = (sy + hy) / 2 + 1.2;
        int[] sleeve = far ? PixelCanvas.ramp(PixelCanvas.mul(shirt[2], 0.82)) : shirt;
        int[] sk = far ? PixelCanvas.ramp(PixelCanvas.mul(skin[2], 0.86)) : skin;
        c.limb(sx, sy, ex, ey, 3.4, 3.1, sleeve);
        c.limb(ex, ey, hx, hy, 2.9, 2.5, tier >= 4 ? leather : sk);
        if (tier >= 2 && tier < 4) c.limb(ex + (hx - ex) * 0.25, ey + (hy - ey) * 0.25, ex + (hx - ex) * 0.5, ey + (hy - ey) * 0.5, 3.0, 3.0, PixelCanvas.ramp(PixelCanvas.hex("e8dcb4")));
        if (tier >= 4) c.shadedEllipse(hx, hy, 3.3, 3.1, leather); else c.shadedEllipse(hx, hy, 3.1, 2.9, sk);
        if (tier >= 4 && !far) c.px((int) hx, (int) hy - 1, gold[4]);
    }

    private static void leg(PixelCanvas c, double hx, double hy, double[] foot, int[] pants, int[] boot, int[] steel,
                            int[] gold, int tier, boolean near) {
        double fx = foot[0], fy = foot[1] - 2;
        double kx = (hx + fx) / 2 + 3, ky = (hy + fy) / 2 + (fy < 58 ? 3 : 0);
        int[] pc = near ? pants : PixelCanvas.ramp(PixelCanvas.mul(pants[2], 0.84));
        int[] bc = near ? boot : PixelCanvas.ramp(PixelCanvas.mul(boot[2], 0.86));
        c.limb(hx, hy, kx, ky, 4.4, 3.9, pc);
        c.limb(kx, ky, fx, fy - 3, 3.7, 3.3, tier >= 3 ? bc : pc);                // shin (boot shaft from tier 3)
        if (tier >= 1 && tier < 3) c.limb(kx + (fx - kx) * 0.45, ky + (fy - 3 - ky) * 0.45, fx, fy - 3, 3.8, 3.6, bc);
        c.shadedEllipse(fx + 2.5, fy, 6.0, 3.4, bc);                              // foot / boot
        c.rect((int) fx - 3, (int) fy + 2, 12, 1, boot[0]);                      // sole
        if (tier >= 4) c.limb(kx + (fx - kx) * 0.12, ky + (fy - 3 - ky) * 0.12, kx + (fx - kx) * 0.22, ky + (fy - 3 - ky) * 0.22, 3.9, 3.9, tier == 5 ? gold : steel);
        else if (tier == 3) c.limb(kx + (fx - kx) * 0.5, ky + (fy - 3 - ky) * 0.5, kx + (fx - kx) * 0.56, ky + (fy - 3 - ky) * 0.56, 3.9, 3.9, PixelCanvas.ramp(PixelCanvas.hex("7e5230")));
        if (tier >= 4) c.px((int) fx + 7, (int) fy + 1, steel[4]);
    }

    private static void head(PixelCanvas c, boolean girl, int tier, int bob, int fl, int[] skin, int[] hair, int[] red, int[] white, int[] gold) {
        int by = bob;
        c.shadedEllipse(29, 14 + by, 14, 13, hair);                       // hair behind the face
        c.shadedEllipse(31, 19 + by, 11.5, 12.5, skin);                   // face
        c.shadedEllipse(32, 24 + by, 9.5, 7.5, skin);                     // chin
        c.shadedEllipse(20.5, 20 + by, 2.4, 3, PixelCanvas.ramp(PixelCanvas.mul(skin[2], 0.92)));   // ear
        // fringe (front hair)
        int[] fx = { 19, 22, 30, 41, 45, 43, 38, 35, 31, 27, 24, 21 };
        int[] fy = { 17, 8, 3, 5, 13, 17, 12, 15, 11, 16, 14, 22 };
        for (int i = 0; i < fy.length; i++) fy[i] += by;
        c.shadedPoly(fx, fy, hair, 0.8);
        c.line(24, 7 + by, 38, 6 + by, hair[4], 1); c.line(25, 9 + by, 33, 7 + by, hair[3], 1);
        c.line(21, 18 + by, 21, 24 + by, hair[1], 2);                      // side lock
        if (!girl) { c.line(18, 12 + by, 17, 20 + by, hair[0], 2); }
        // eyes
        eye(c, 37, 21 + by, 3.1, 4.3, girl, white);
        eye(c, 28.5, 21 + by, 2.5, 3.9, girl, white);
        c.line(34, 14 + by, 41, 13 + by, hair[0], 1); c.line(25, 15 + by, 31, 14 + by, hair[0], 1);   // brows
        c.px(41, 25 + by, skin[1]); c.px(42, 26 + by, skin[1]);                                       // nose
        int mouth = PixelCanvas.hex("b0524c");
        c.px(34, 29 + by, mouth); c.px(35, 30 + by, mouth); c.px(36, 30 + by, mouth); c.px(37, 29 + by, mouth);
        if (girl) { c.ellipse(41, 27 + by, 2.6, 1.4, PixelCanvas.hex("eca29c")); c.ellipse(27, 28 + by, 2, 1.1, PixelCanvas.hex("eca29c")); }
        // hair accessories
        if (tier < 3 && girl) {
            int[] pink = PixelCanvas.ramp(PixelCanvas.hex("e8407a"));
            c.shadedEllipse(23, 8 + by, 3.4, 2.6, pink); c.shadedEllipse(28, 6 + by, 3.4, 2.6, pink); c.shadedEllipse(25.5, 7.5 + by, 1.6, 1.6, PixelCanvas.ramp(PixelCanvas.hex("ff9ac0")));
        }
        if (tier >= 3) {                                                 // headband + tails
            c.shadedPoly(new int[] { 19, 31, 44, 44, 31, 19 }, new int[] { 13 + by, 8 + by, 11 + by, 15 + by, 12 + by, 17 + by }, red, 0.5);
            c.shadedPoly(new int[] { 20, 14 - fl, 8 - fl, 11 - fl, 19 }, new int[] { 14 + by, 16 + by + fl, 22 + by + fl, 25 + by + fl, 18 + by }, red, 0.6);
        }
        if (tier >= 5) {                                                 // feather
            c.limb(22, 11 + by, 14, 1 + by, 1.4, 0.8, white);
            c.line(21, 9 + by, 15, 4 + by, PixelCanvas.hex("7fe8ff"), 1);
            c.line(23, 10 + by, 18, 3 + by, PixelCanvas.hex("bfeeff"), 1);
            c.px(13, 1 + by, PixelCanvas.hex("ffffff"));
        }
    }

    private static void eye(PixelCanvas c, double cx, double cy, double rx, double ry, boolean girl, int[] white) {
        c.shadedEllipse(cx, cy, rx, ry, white, true);
        c.ellipse(cx + 0.8, cy + 0.4, rx * 0.72, ry * 0.8, PixelCanvas.hex("3a2418"));
        c.ellipse(cx + 0.9, cy + 0.6, rx * 0.42, ry * 0.5, PixelCanvas.hex("120c10"));
        c.px((int) (cx + 0.4), (int) (cy - ry * 0.45), PixelCanvas.hex("ffffff"));
        c.px((int) (cx + 1.6), (int) (cy + ry * 0.3), PixelCanvas.hex("c8d8ff"));
        c.line((int) (cx - rx), (int) (cy - ry), (int) (cx + rx), (int) (cy - ry), PixelCanvas.hex("1a1018"), girl ? 2 : 1);
    }
}

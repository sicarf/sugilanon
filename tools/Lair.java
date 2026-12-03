package sugilanon.tools;

import java.util.Random;

import static sugilanon.tools.Cv.*;
import static sugilanon.tools.EnvArtist.*;

/** The Tikbalang lair (level 4): a giant horse-skull idol between two burning torches, bone piles and skull stakes. */
final class Lair {
    private Lair() { }

    static final String E = "lair";
    static final int[] BONE = { 0xF0E4C8, 0xD0BE9C, 0xA89478, 0x7A6A58, 0x4A3E36 }, STONE = { 0x7A6A6A, 0x5A4C4E, 0x403538, 0x2A2224 };

    static void flame(Cv c, int cx, int base, int h) {
        c.blob(cx, base - h / 2, h * 0.38, h * 0.55, ramp(4, 0xFFF4B0, 0xFFC040, 0xF07020, 0xB03010), 0, -0.6);
        c.poly(0xFFC040, cx - 2, (int) (base - h * 0.6), cx, base - h - 3, cx + 2, (int) (base - h * 0.6));
    }

    static Cv skull(int w, int h, boolean big) {
        Cv c = new Cv(w, h);
        double s = w / 64.0;
        c.blob(w * 0.42, h * 0.34, 19 * s, 17 * s, BONE, -0.6, -0.8);                       // cranium
        c.poly(BONE[1], (int) (w * 0.5), (int) (h * 0.3), (int) (w * 0.9), (int) (h * 0.46), (int) (w * 0.94), (int) (h * 0.72), (int) (w * 0.78), (int) (h * 0.78), (int) (w * 0.5), (int) (h * 0.62));   // long horse snout
        c.poly(BONE[0], (int) (w * 0.5), (int) (h * 0.3), (int) (w * 0.9), (int) (h * 0.46), (int) (w * 0.5), (int) (h * 0.5));
        c.poly(BONE[3], (int) (w * 0.6), (int) (h * 0.66), (int) (w * 0.94), (int) (h * 0.74), (int) (w * 0.86), (int) (h * 0.8), (int) (w * 0.56), (int) (h * 0.72));
        c.ellipse(w * 0.38, h * 0.36, 6 * s, 7 * s, 0x1C0808); c.ellipse(w * 0.38, h * 0.37, 3.4 * s, 4.4 * s, 0xE82810); c.set((int) (w * 0.37), (int) (h * 0.34), 0xFFC080);   // glowing eye
        c.ellipse(w * 0.88, h * 0.55, 1.6 * s, 2.2 * s, 0x1C0808);                                                                                                                    // nostril
        for (int i = 0; i < 6; i++) c.rect((int) (w * (0.62 + i * 0.05)), (int) (h * 0.72) + (i % 2), Math.max(1, (int) (2 * s)), (int) (4 * s), BONE[0]);                            // teeth
        c.poly(BONE[2], (int) (w * 0.2), (int) (h * 0.22), (int) (w * 0.12), (int) (h * 0.02), (int) (w * 0.3), (int) (h * 0.16));                                                    // ear / horn
        c.poly(BONE[2], (int) (w * 0.4), (int) (h * 0.16), (int) (w * 0.36), (int) (h * 0.0), (int) (w * 0.48), (int) (h * 0.14));
        c.outline(0x140808);
        return c;
    }

    static void stipple(Cv c, double cx, double cy, double rad, int color, double strength) {
        for (int y = (int) (cy - rad); y <= cy + rad; y++) for (int x = (int) (cx - rad); x <= cx + rad; x++) {
            double d = Math.hypot(x - cx, y - cy) / rad;
            if (d < 1 && (1 - d) * (1 - d) * strength > bayer(x, y)) c.set(x, y, color);
        }
    }

    static void eyes(Cv c, java.util.Random r, int n, int ymin, int ymax, int col) {
        for (int i = 0; i < n; i++) { int ex = 14 + r.nextInt(484), ey = ymin + r.nextInt(ymax - ymin), sp = 5 + r.nextInt(5); c.rect(ex, ey, 3, 2, col); c.rect(ex + sp, ey, 3, 2, col); c.set(ex + 1, ey, 0xFFF0C0); c.set(ex + sp + 1, ey, 0xFFF0C0); }
    }

    static void chain(Cv c, int x, int y0, int y1, int col) {
        for (int y = y0; y < y1; y += 4) { c.rect(x - 1, y, 3, 3, col); c.rect(x, y + 1, 1, 1, 0x4A2A1A); }
    }

    static void make() throws Exception {
        Pal p = new Pal();
        p.stone = ramp(6, 0x6A4A44, 0x523432, 0x3C2624, 0x2A1A18, 0x120A0A); p.mortar = 0x0A0505; p.top = ramp(4, 0xC8602C, 0x8A3A1C, 0x5A2414, 0x341410);
        int edge = p.stone[p.stone.length - 1];
        save(stoneTile(p, 7100, true, true), E, "tiles/moss_stone_top", 1);
        save(stoneTile(p, 7200, false, true), E, "tiles/moss_stone_fill", 1);
        save(cut(stoneTile(p, 7300, false, true), true, 0, 10, 14, 7301, edge), E, "tiles/stone_wall_left", 1);
        save(cut(stoneTile(p, 7400, false, true), false, 0, 10, 14, 7401, edge), E, "tiles/stone_wall_right", 1);
        far(); mid(); near(); landmark(); drawProps();
        props(E, "torch low", "horse_skull low", "bone_pile low", "skull_stakes low", "brazier_lit low", "rib_cage low", "cracked_urn low", "skull_stakes low", "broken_stump low", "cracked_boulder low", "ruin_pillar low", "dry_shrub low",
                "root_arch low", "coal_pile low", "broken_brazier low", "hanging_chains hang", "hanging_cage hang", "hanging_roots hang");
    }

    static void far() throws Exception {
        Cv c = new Cv(512, 288);
        skyGradient(c, 0, 288, new int[] { 0x050203, 0x0E0606, 0x1C0A08, 0x341208, 0x6A2A0E });
        Random r = rnd(77);
        for (int k = 0; k < 3; k++) { int[] col = ramp(8, 0x2A1210, 0x1A0A08, 0x0E0504); ridge(c, 214 + k * 24, 56 - k * 8, 0.016 + k * 0.01, 90 + k, col, 0x7A3414, false); }
        Cv sk = skull(150, 112, true);                                                                       // a giant horse skull carved into the far wall, only its eyes still burn
        for (int y = 0; y < sk.h; y++) for (int x = 0; x < sk.w; x++) if (sk.solid(x, y)) { int col = sk.get(x, y) & 0xFFFFFF; sk.set(x, y, (col == 0xE82810 || col == 0xFFC080) ? col : mix(col, 0x0A0403, 0.86)); }
        c.paste(sk, 180, 64);
        stipple(c, 180 + 150 * 0.38, 64 + 112 * 0.37, 26, 0x6A1608, 0.8);
        for (int i = 0; i < 6; i++) { int x = 30 + i * 90 + r.nextInt(30); chain(c, x, 0, 60 + r.nextInt(80), 0x1A1210); }
        for (int i = 0; i < 4; i++) { int x = 60 + i * 130 + r.nextInt(30); stipple(c, x, 288, 90, 0x8A2C0C, 0.9); stipple(c, x, 288, 40, 0xE05A18, 0.9); }       // fires burning far below
        for (int x = 0; x < 512; x++) { double h = 24 + 56 * fbm(x * 0.03, 301); for (int y = 0; y < h; y++) c.set(x, y, mix(0x0A0403, 0x040202, y / h)); if (h > 8) { c.set(x, (int) h, 0x5A2410); } }      // the cavern roof
        for (int i = 0; i < 16; i++) { int x = r.nextInt(512); int h = 20 + r.nextInt(40); c.poly(0x050202, x - 5, 40, x + 5, 40, x, 40 + h); }
        eyes(c, r, 14, 90, 230, 0xFFA020);
        master(c, E, "background_far_master", 2); save(c, E, "bg/far", 2);
    }

    static void mid() throws Exception {
        Cv c = new Cv(512, 288);
        Random r = rnd(88);
        for (int i = 0; i < 5; i++) {
            int x = 40 + i * 106 + r.nextInt(30), w = 26, top = 50 + r.nextInt(40);
            c.rect(x - w / 2, top, w, 288 - top, 0x2A1816); c.rect(x - w / 2, top, 5, 288 - top, 0x4A2A22); c.rect(x + w / 2 - 4, top, 4, 288 - top, 0x140A08);
            for (int y = top; y < 288; y += 14) c.rect(x - w / 2, y, w, 1, 0x140A08);
            c.rect(x - w / 2 - 4, top - 6, w + 8, 8, 0x3A2420); c.rect(x - w / 2 - 4, top - 6, w + 8, 2, 0x5A3A30);
            Cv hd = skull(34, 26, false); for (int yy = 0; yy < hd.h; yy++) for (int xx = 0; xx < hd.w; xx++) if (hd.solid(xx, yy)) { int col = hd.get(xx, yy) & 0xFFFFFF; hd.set(xx, yy, (col == 0xE82810 || col == 0xFFC080) ? col : mix(col, 0x1A0A08, 0.55)); }
            c.paste(hd, x - 17, top + 26);
            int ty = top + 90; c.rect(x + w / 2 + 2, ty, 3, 10, 0x1A1210); flame(c, x + w / 2 + 3, ty, 16); stipple(c, x + w / 2 + 3, ty - 8, 34, 0xB04A14, 0.55);          // a wall torch
            for (int k = 0; k < 3; k++) { int sx = x - 20 + k * 10 + r.nextInt(6); c.ellipse(sx, 286, 6, 4, 0xCFC0A0); c.ellipse(sx - 1, 283, 4, 3, 0xE8DCC0); c.rect(sx - 3, 282, 2, 2, 0x0A0403); c.rect(sx + 1, 282, 2, 2, 0x0A0403); }      // skulls at its feet
        }
        for (int i = 0; i < 4; i++) { int x = 70 + i * 120 + r.nextInt(40), len = 70 + r.nextInt(60); chain(c, x, 0, len, 0x2A1A14); c.rect(x - 9, len, 18, 22, 0x2A1A14); for (int b = 0; b < 18; b += 4) c.rect(x - 9 + b, len, 1, 22, 0x0A0403); c.rect(x - 9, len, 18, 2, 0x4A3A30); c.rect(x - 9, len + 20, 18, 2, 0x4A3A30); c.ellipse(x, len + 12, 4, 4, 0xCFC0A0); c.rect(x - 2, len + 11, 2, 2, 0x0A0403); c.rect(x + 1, len + 11, 2, 2, 0x0A0403); }   // hanging cages with skulls
        eyes(c, r, 8, 40, 200, 0xFF4010);
        c.rim(0xD0602A, 0.45); c.outline(0x060202);
        master(c, E, "background_mid_master", 2); save(c, E, "bg/mid", 2);
    }

    static void near() throws Exception {
        Cv c = new Cv(512, 288);
        Random r = rnd(99);
        for (int side = 0; side < 2; side++) for (int k = 0; k < 5; k++) {
            int x = side == 0 ? 8 + k * 24 : 503 - k * 24, hh = 76 - k * 12 + r.nextInt(14), hw = 15 - k;
            c.poly(0x1E100E, x - hw, 0, x + hw, 0, x + r.nextInt(5) - 2, hh); c.poly(0x3A2018, x - hw, 0, x - 2, 0, x, hh); c.poly(0x0C0605, x + hw - 4, 0, x + hw, 0, x + 2, hh - 4);
        }
        for (int i = 0; i < 4; i++) chain(c, 60 + i * 130 + r.nextInt(30), 0, 40 + r.nextInt(50), 0x1A1210);
        for (int i = 0; i < 6; i++) { int x = (i < 3 ? 6 + i * 10 : 500 - (i - 3) * 10), h = 18 + r.nextInt(22); c.poly(0xCFC0A0, x - 3, 288, x, 288 - h, x + 3, 288); c.poly(0x8A7A62, x, 288, x, 288 - h, x + 3, 288); }     // bone spikes in the lower corners
        c.rim(0x7A3414, 0.4); c.outline(0x040202);
        for (int y = 258; y < 288; y++) for (int x = 0; x < 512; x++) { double f = noise2(x / 24.0, y / 5.0, 3) * ((y - 258) / 30.0); if (f > 0.34 + bayer(x, y) * 0.3 && !c.solid(x, y)) c.set(x, y, 0x5A1C0A); }       // red haze along the bottom
        master(c, E, "background_near_master", 2); save(c, E, "bg/near", 2);
    }

    static void landmark() throws Exception {
        Cv c = new Cv(128, 160);
        int g = 156;
        for (int i = 0; i < 4; i++) { int w = 100 - i * 11, y = g - i * 12; c.rect(64 - w / 2, y - 12, w, 12, STONE[1]); c.rect(64 - w / 2, y - 12, w, 2, STONE[0]); c.rect(64 - w / 2, y - 2, w, 2, STONE[3]); for (int k = 0; k < w; k += 22) c.rect(64 - w / 2 + k, y - 12, 1, 12, STONE[3]); }
        for (int i = 0; i < 9; i++) { int x = 22 + i * 10; c.poly(0x1A0E0C, x - 4, 86, x, 40 + (i % 3) * 8 - (i == 4 ? 14 : 0), x + 4, 86); }                           // spikes of a mane behind the skull
        c.tube(34, 70, 14, 30, -8, 6, 2, BONE[2]); c.tube(94, 70, 114, 30, 8, 6, 2, BONE[2]);                                                           // horns
        Cv sk = skull(74, 62, true);
        c.paste(sk, 28, 52);
        for (int side = 0; side < 2; side++) { int x = side == 0 ? 10 : 118;
            c.rect(x - 3, g - 60, 6, 60, STONE[2]); c.rect(x - 3, g - 60, 2, 60, STONE[0]); c.rect(x - 8, g - 68, 16, 8, STONE[1]); c.rect(x - 8, g - 68, 16, 2, STONE[0]);
            flame(c, x, g - 68, 26); }
        Random r = rnd(9);
        for (int i = 0; i < 12; i++) { int sx = 14 + r.nextInt(100); c.ellipse(sx, g - 3 - r.nextInt(6), 4, 3, BONE[1 + r.nextInt(3)]); }
        for (int i = 0; i < 4; i++) { int sx = 30 + i * 22; c.blob(sx, g - 54, 6, 6, BONE, -0.5, -0.8); c.rect(sx - 3, g - 55, 2, 2, 0x140808); c.rect(sx + 1, g - 55, 2, 2, 0x140808); }   // skulls on the steps
        c.outline(0x140808);
        glow(c, 64, 84, 74, 0xFF4A20, 0.45);
        master(c, E, "landmark_master", 4); save(c, E, "tree", 2);
    }

    static void drawProps() throws Exception {
        // props
        { Cv p = new Cv(64, 64); Cv s2 = skull(52, 38, false); p.paste(s2, 6, 24); p.ellipse(32, 60, 22, 3, 0x2A1E1E); p.outline(0x140808); save(p, E, "props/horse_skull", 1); }
        { Cv p = new Cv(64, 64); Random q = rnd(3);
          for (int i = 0; i < 8; i++) { int x = 10 + q.nextInt(44), y = 52 + q.nextInt(8); p.line(x, y, x + 10 + q.nextInt(8), y - 2 + q.nextInt(5), BONE[q.nextInt(3)], 2); p.ellipse(x, y, 2.5, 2.5, BONE[0]); }
          p.blob(40, 50, 7, 6, BONE, -0.5, -0.8); p.set(38, 49, 0x140808); p.set(42, 49, 0x140808); p.outline(0x140808); save(p, E, "props/bone_pile", 1); }
        { Cv p = new Cv(64, 64);
          for (int i = 0; i < 3; i++) { int x = 14 + i * 18, h = 40 + (i % 2) * 8; p.rect(x, 61 - h, 3, h, 0x5A3E2C); p.rect(x, 61 - h, 1, h, 0x8A6240); p.poly(0x8A8A98, x - 1, 61 - h, x + 1, 61 - h - 8, x + 4, 61 - h); p.blob(x + 1, 61 - h - 4, 6, 6, BONE, -0.5, -0.8); p.set(x - 1, 61 - h - 5, 0x140808); p.set(x + 3, 61 - h - 5, 0x140808); }
          p.outline(0x140808); save(p, E, "props/skull_stakes", 1); }
        { Cv p = new Cv(64, 64); int[] cl = ramp(4, 0xC88A5A, 0x9A5E3C, 0x6A3E2A, 0x3E241C);
          p.blob(32, 42, 14, 18, cl, -0.6, -0.7); p.rect(26, 22, 12, 6, cl[1]); p.line(26, 34, 34, 48, 0x140808, 1); p.line(34, 48, 30, 58, 0x140808, 1); p.set(27, 36, 0xFFB040); p.set(28, 37, 0xFFB040);
          p.ellipse(32, 60, 16, 2.5, 0x2A1E1E); p.outline(0x140808); save(p, E, "props/cracked_urn", 1); }
        { Cv p = new Cv(64, 64); for (int i = 0; i < 4; i++) { int x = 12 + i * 14; for (int k = 0; k < 28 + (i % 2) * 10; k++) { p.set(x + (int) (Math.sin(k * 0.5) * 1.2), 2 + k, 0x8A8A98); p.set(x + 1 + (int) (Math.sin(k * 0.5) * 1.2), 2 + k, 0x4A4A58); } p.ellipse(x, 34 + (i % 2) * 10, 3, 2, 0x6A6A78); }
          p.rect(6, 0, 52, 3, 0x3A3036); p.outline(0x140808); save(p, E, "props/hanging_chains", 1); }
        { Cv p = new Cv(64, 64); p.poly(0x2A2024, 14, 58, 20, 36, 44, 36, 50, 58); p.poly(0x4A3A3E, 14, 58, 20, 36, 30, 36, 28, 58); p.rect(10, 32, 44, 5, 0x3A3036); p.rect(10, 32, 44, 1, 0x6A5A5E); p.rect(22, 58, 20, 3, 0x2A2024);
          flame(p, 32, 34, 24); p.outline(0x140808); stipple(p, 32, 24, 22, 0xB04A14, 0.4); save(p, E, "props/brazier_lit", 1); }
        { Cv p = new Cv(64, 64); p.rect(30, 30, 4, 30, 0xCFC0A0); for (int i = 0; i < 4; i++) { p.tube(32, 34 + i * 6, 12 + i * 2, 40 + i * 5, -4, 3, 2, 0xE8DCC0); p.tube(32, 34 + i * 6, 52 - i * 2, 40 + i * 5, 4, 3, 2, 0xE8DCC0); } p.blob(32, 24, 7, 6, BONE, -0.5, -0.8); p.rect(29, 23, 2, 2, 0x140808); p.rect(33, 23, 2, 2, 0x140808);
          p.outline(0x140808); save(p, E, "props/rib_cage", 1); }
        { Cv p = new Cv(64, 64); for (int y = 0; y < 16; y += 4) p.rect(31, y, 2, 3, 0x6A6A78); p.rect(16, 16, 32, 30, 0x2A2024); for (int b = 0; b < 32; b += 5) p.rect(16 + b, 16, 1, 30, 0x0A0403); p.rect(16, 16, 32, 2, 0x5A4A4E); p.rect(16, 44, 32, 2, 0x5A4A4E); p.blob(32, 32, 6, 6, BONE, -0.5, -0.8); p.rect(29, 31, 2, 2, 0x140808); p.rect(33, 31, 2, 2, 0x140808);
          p.outline(0x140808); save(p, E, "props/hanging_cage", 1); }
    }
}

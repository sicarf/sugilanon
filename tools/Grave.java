package sugilanon.tools;

import java.util.Random;

import static sugilanon.tools.Cv.*;
import static sugilanon.tools.EnvArtist.*;

/** The haunted graveyard (level 3): a huge moon, a lit chapel on a hill, iron fences, gravestones, dead trees, cobwebs and a crypt with a green glow. */
final class Grave {
    private Grave() { }

    static final String E = "graveyard";
    static final int[] STONE = { 0x9AACC4, 0x748AA6, 0x52667F, 0x36465C, 0x1E2A3C }, DARK = { 0x0E1A2C, 0x0A1220 };

    static void deadTree(Cv c, double x, double y, double len, double ang, double thick, int depth, int col, Random r) {
        double x1 = x + Math.cos(ang) * len, y1 = y + Math.sin(ang) * len;
        c.tube(x, y, x1, y1, (r.nextDouble() - 0.5) * len * 0.3, thick, Math.max(1, thick * 0.65), col);
        if (depth <= 0) return;
        int n = depth > 2 ? 2 : 2 + r.nextInt(2);
        for (int i = 0; i < n; i++) deadTree(c, x1, y1, len * (0.62 + r.nextDouble() * 0.15), ang + (i - (n - 1) / 2.0) * (0.55 + r.nextDouble() * 0.3), Math.max(1, thick * 0.65), depth - 1, col, r);
    }

    static void make() throws Exception {
        // crypt stone for the ledges (brick walls) and the soil of the ground stay the moonlit hand-made tiles
        Pal p = new Pal();
        p.stone = ramp(6, 0x6A7C94, 0x52627C, 0x3C4A62, 0x2A3548, 0x161E2E); p.mortar = 0x0C121C; p.top = ramp(4, 0x9CB8A0, 0x6A8C7C, 0x46665C, 0x2C4440);
        crypt(p);
        far(); mid(); near(); landmark(); drawProps();
        props(E, "gravestone low", "grave_cross low", "grave_slab low", "dead_tree_small low", "skull_pile low", "candles low", "coffin low", "bony_hand low", "crow_cross low", "bony_hand low", "lantern_post low", "gravestone low",
                "dead_sapling low", "dry_shrub low", "broken_stump low", "cracked_boulder low", "root_arch low", "hanging_cobweb hang", "hanging_branch hang", "hanging_roots hang");
    }

    static void crypt(Pal p) throws Exception {
        int edge = p.stone[p.stone.length - 1];
        save(stoneTile(p, 9100, true, true), E, "tiles/moss_stone_top", 1);
        save(stoneTile(p, 9200, false, true), E, "tiles/moss_stone_fill", 1);
        save(cut(stoneTile(p, 9300, false, true), true, 0, 10, 14, 9301, edge), E, "tiles/stone_wall_left", 1);
        save(cut(stoneTile(p, 9400, false, true), false, 0, 10, 14, 9401, edge), E, "tiles/stone_wall_right", 1);
    }

    static void far() throws Exception {
        Cv c = new Cv(512, 288);
        skyGradient(c, 0, 240, new int[] { 0x040818, 0x0A1430, 0x14264A, 0x223E68, 0x3C5E88 });
        Random r = rnd(3);
        for (int i = 0; i < 170; i++) { int x = r.nextInt(512), y = r.nextInt(170); c.set(x, y, i % 4 == 0 ? 0xFFFFFF : 0xB8CCE8); if (i % 17 == 0) { c.set(x + 1, y, 0xB8CCE8); c.set(x - 1, y, 0xB8CCE8); c.set(x, y + 1, 0xB8CCE8); c.set(x, y - 1, 0xB8CCE8); } }
        glow(c, 340, 96, 150, 0x5E8A78, 1.0); glow(c, 340, 96, 84, 0x9CC8A8, 1.0);
        c.blob(340, 96, 38, 38, ramp(4, 0xEAF8E8, 0xC4DCC0, 0x90AC98), -0.4, -0.6);                              // a big sickly moon
        for (int i = 0; i < 7; i++) { int cx = 326 + r.nextInt(26) - 8, cy = 84 + r.nextInt(30) - 8; if (Math.hypot(cx - 340, cy - 96) < 26) c.ellipse(cx, cy, 2 + r.nextInt(4), 2 + r.nextInt(3), 0xB0C2DC); }
        for (int i = 0; i < 8; i++) { int cx = 20 + i * 66 + r.nextInt(24), cy = 40 + r.nextInt(120), len = 3 + r.nextInt(4);
            for (int k = 0; k < len; k++) c.blob(cx + k * 10, cy + (k % 2) * 2, 13 + r.nextInt(5), 3 + r.nextInt(2), ramp(4, 0x7C98C0, 0x3C5882, 0x1E3158, 0x101E3E), 0, -1); }
        for (int i = 0; i < 9; i++) {                                                                 // bats flying across the moon
            int bx = 270 + r.nextInt(150), by = 52 + r.nextInt(90), wl = 4 + r.nextInt(3);
            c.poly(0x04080E, bx, by, bx - wl, by - 2, bx - wl * 2, by + 1, bx - wl, by + 1); c.poly(0x04080E, bx, by, bx + wl, by - 2, bx + wl * 2, by + 1, bx + wl, by + 1); c.rect(bx - 1, by - 1, 3, 3, 0x04080E);
        }
        ridge(c, 220, 56, 0.014, 81, ramp(10, 0x24406A, 0x182C50, 0x0E1A34), 0x6A8CB8, false);
        for (int i = 0; i < 7; i++) {                                                                  // floating gravestones hovering over the far hills, lit green from below
            int fx = 30 + i * 70 + r.nextInt(30), fy = 150 + r.nextInt(60), fw = 8 + r.nextInt(8), fh = 10 + r.nextInt(8);
            c.poly(0x0C1626, fx - fw / 2, fy + fh, fx - fw / 2 + 1, fy, fx + fw / 2 - 1, fy + 2, fx + fw / 2, fy + fh);
            c.rect(fx - fw / 2, fy, 1, fh, 0x3A5A78); c.rect(fx - fw / 2, fy, fw, 1, 0x3A5A78);
            for (int k = 0; k < 5; k++) c.set(fx - 3 + k * 2 + (k % 2), fy + fh + 2 + k % 3, 0x58FFB0);
        }
        ridge(c, 248, 40, 0.025, 82, ramp(10, 0x12203C, 0x0A1428, 0x060C1A), 0x3A5A88, false);
        for (int i = 0; i < 9; i++) deadTree(c, 20 + i * 58 + r.nextInt(20), 252, 22 + r.nextInt(14), -Math.PI / 2 + (r.nextDouble() - 0.5) * 0.5, 3, 3, 0x060C18, r);
        for (int i = 0; i < 3; i++) {                                                                  // pale green spirit lights hanging in the air
            int lx = 60 + i * 170 + r.nextInt(50), ly = 120 + r.nextInt(70);
            c.blob(lx, ly, 3, 3, ramp(3, 0xE0FFE8, 0x58FFB0, 0x28B070), 0, -0.4); glow(c, lx, ly, 22, 0x58FFB0, 0.8);
        }
        for (int i = 0; i < 4; i++) { int tx = 40 + i * 120 + r.nextInt(30), ty = 236 + r.nextInt(6); c.ellipse(tx, ty - 22, 4, 3, 0x04080E); c.poly(0x04080E, tx + 3, ty - 22, tx + 8, ty - 21, tx + 3, ty - 20); }    // crows
        for (int g2 = 0; g2 < 3; g2++) {                                                             // pale ghosts drifting in the mist (stippled, see-through)
            int ghx = 80 + g2 * 150 + r.nextInt(40), ghy = 196 + r.nextInt(18), hh = 40;
            for (int y = 0; y < hh; y++) { int w = 6 + (int) (Math.sin(y * 0.2) * 2) + y / 6; for (int x = -w; x <= w; x++) { double wave = Math.sin(y * 0.4 + g2) * 2 * (y / (double) hh); if (bayer(ghx + x, ghy + y) < 0.65 - y * 0.011 && c.solid((int) (ghx + x + wave), ghy + y)) c.set((int) (ghx + x + wave), ghy + y, mix(c.get((int) (ghx + x + wave), ghy + y) & 0xFFFFFF, 0xB8D8E8, 0.7)); } }
            c.rect(ghx - 3, ghy + 8, 2, 4, 0x04080E); c.rect(ghx + 2, ghy + 8, 2, 4, 0x04080E);
        }
        for (int y = 200; y < 262; y++) for (int x = 0; x < 512; x++) { double f = Math.max(0, 1 - Math.abs(y - 238) / 24.0) * (0.55 + 0.45 * noise2(x / 38.0, y / 6.0, 9)); if (f > bayer(x, y) * 0.8 && c.solid(x, y)) c.set(x, y, mix(c.get(x, y) & 0xFFFFFF, 0x6C8CB8, 0.5)); }   // ground mist
        master(c, E, "background_far_master", 2); save(c, E, "bg/far", 2);
    }

    static void mid() throws Exception {
        Cv c = new Cv(512, 288);
        Random r = rnd(11);
        for (int i = 0; i < 3; i++) deadTree(c, 40 + i * 200 + r.nextInt(40), 292, 62 + r.nextInt(20), -Math.PI / 2 + (r.nextDouble() - 0.5) * 0.3, 9, 4, 0x0A1220, r);
        for (int i = 0; i < 12; i++) {                                                                        // gravestones behind the fence
            int x = 14 + i * 42 + r.nextInt(14), h = 22 + r.nextInt(26), w = 14 + r.nextInt(8), k = i % 3;
            if (k == 0) { c.rect(x - w / 2, 288 - h, w, h, 0x0E1A2C); c.ellipse(x, 288 - h, w / 2.0, w / 2.0, 0x0E1A2C); }
            else if (k == 1) { c.rect(x - 3, 288 - h - 10, 6, h + 10, 0x0E1A2C); c.rect(x - 9, 288 - h - 2, 18, 6, 0x0E1A2C); }
            else c.poly(0x0E1A2C, x - w / 2, 288, x - w / 2 + 2, 288 - h, x + w / 2 - 2, 288 - h + 3, x + w / 2, 288);
        }
        for (int i = 0; i < 6; i++) {                                                                   // gravestones hovering, slowly turning in the other dimension
            int fx = 30 + i * 84 + r.nextInt(30), fy = 200 + r.nextInt(30), fw = 12 + r.nextInt(8), fh = 16 + r.nextInt(10);
            c.poly(0x0E1A2C, fx - fw / 2, fy + fh, fx - fw / 2 + 2, fy, fx + fw / 2 - 2, fy + 3, fx + fw / 2, fy + fh);
            for (int k = 0; k < 7; k++) c.set(fx - 5 + k * 2, fy + fh + 3 + (k % 3), 0x58FFB0);
        }
        for (int i = 0; i < 9; i++) { int ex = 30 + r.nextInt(450), ey = 150 + r.nextInt(100); c.rect(ex, ey, 3, 2, 0xFF2020); c.rect(ex + 8, ey, 3, 2, 0xFF2020); c.set(ex + 1, ey, 0xFFC0A0); c.set(ex + 9, ey, 0xFFC0A0); }       // eyes watching from the dark
        c.rim(0x4A6C98, 0.5);
        for (int y = 244; y < 288; y++) for (int x = 0; x < 512; x++) { double f = noise2(x / 30.0, y / 7.0, 5) * (0.35 + (y - 244) / 60.0); if (f > 0.46 + bayer(x, y) * 0.35) c.set(x, y, 0x6C8CB8); }   // low drifting mist
        master(c, E, "background_mid_master", 2); save(c, E, "bg/mid", 2);
    }

    static void near() throws Exception {
        Cv c = new Cv(512, 288);
        Random r = rnd(23);
        deadTree(c, 0, 6, 70, 0.28, 8, 4, 0x080E1A, r); deadTree(c, 511, 6, 70, Math.PI - 0.28, 8, 4, 0x080E1A, r);
        for (int side = 0; side < 2; side++) {                                                                  // cobwebs in the corners
            int sx = side == 0 ? 2 : 509, d = side == 0 ? 1 : -1;
            for (int k = 1; k <= 4; k++) { c.line(sx, 8 + k * 9, sx + d * (k * 10), 8, 0xC8D8E8, 1); }
            for (int k = 1; k <= 5; k++) { int len = k * 8; c.line(sx + d * len, 8, sx, 8 + len, 0xC8D8E8, 1); }
            c.line(sx, 8, sx + d * 50, 8, 0xC8D8E8, 1); c.line(sx, 8, sx, 58, 0xC8D8E8, 1);
        }
        c.rim(0x3A5A88, 0.4); c.outline(0x04060C);
        for (int y = 262; y < 288; y++) for (int x = 0; x < 512; x++) { double f = noise2(x / 22.0, y / 5.0, 7) * 0.9 * ((y - 262) / 26.0); if (f > 0.35 + bayer(x, y) * 0.3 && !c.solid(x, y)) c.set(x, y, 0x8CA8D0); }     // fog at the bottom edge
        master(c, E, "background_near_master", 2); save(c, E, "bg/near", 2);
    }

    static void landmark() throws Exception {
        Cv c = new Cv(128, 160);
        int g = 156; Random r = rnd(5);
        int[] bark = ramp(5, 0x6A7C94, 0x4A5A74, 0x32405A, 0x1E2A40, 0x0E1624);
        for (int i = 0; i < 7; i++) c.tube(64 + (i - 3) * 4, g - 50, 64 + (i - 3) * 20, g - 2, i % 2 == 0 ? 7 : -7, 10, 3, bark[2]);       // roots, writhing out like fingers
        c.poly(bark[2], 38, g - 6, 44, g - 70, 52, g - 112, 76, g - 112, 84, g - 70, 90, g - 6);
        for (int y = g - 114; y < g - 4; y++) for (int x = 34; x < 96; x++) if (c.solid(x, y)) { double t = (x - 40) / 50.0 + (noise2(x / 2.0, y / 9.0, 4) - 0.5) * 0.6; c.set(x, y, bark[Math.min(4, Math.max(0, (int) (t * 5)))]); }
        for (int i = 0; i < 6; i++) { double a = -Math.PI / 2 + (i - 2.5) * 0.45; deadTree(c, 64 + (i - 2.5) * 5, g - 108, 26, a, 6, 3, bark[2], r); }                 // bare branches clawing at the sky
        for (int y = g - 108; y < g - 20; y++) for (int x = 30; x < 100; x++) if (c.solid(x, y) && (c.get(x, y) & 0xFFFFFF) == bark[2]) c.set(x, y, bark[(x + y) % 5 < 2 ? 3 : 2]);
        c.ellipse(64, g - 44, 13, 22, 0x04080E);                                                                                      // a hollow that opens into somewhere else
        for (int i = 0; i < 40; i++) { double a = i * 0.35, rad = 3 + i * 0.28; int px = (int) (64 + Math.cos(a) * rad * 0.7), py = (int) (g - 44 + Math.sin(a) * rad * 1.1); if (c.solid(px, py)) c.set(px, py, i % 3 == 0 ? 0xB8FFD8 : 0x58FFB0); }   // a green whirl
        c.ellipse(64, g - 44, 3, 5, 0xE8FFF0);
        c.rect(58, g - 70, 3, 3, 0x58FFB0); c.rect(68, g - 70, 3, 3, 0x58FFB0);                                                        // eyes in the bark
        for (int i = 0; i < 6; i++) {                                                                                                  // standing stones circle it, and gravestones float up
            int sx = 8 + i * 22, sh = 14 + r.nextInt(14); if (sx > 34 && sx < 96) continue;
            c.poly(0x32405A, sx - 6, g, sx - 4, g - sh, sx + 4, g - sh + 2, sx + 6, g); c.rect(sx - 6, g - sh, 1, sh, 0x6A7C94);
        }
        for (int i = 0; i < 4; i++) { int fx = 16 + i * 32 + r.nextInt(8), fy = 40 + r.nextInt(50); c.poly(0x32405A, fx - 5, fy + 12, fx - 4, fy, fx + 4, fy + 2, fx + 5, fy + 12); c.rect(fx - 5, fy, 1, 12, 0x6A7C94); for (int k = 0; k < 4; k++) c.set(fx - 3 + k * 2, fy + 15 + k % 2, 0x58FFB0); }
        for (int side = 0; side < 2; side++) { int x = side == 0 ? 8 : 120; c.rect(x - 1, g - 38, 2, 38, 0x1C2638); c.blob(x, g - 44, 4, 5, ramp(3, 0xE0FFE8, 0x58FFB0, 0x28B070), 0, -0.4); }
        c.outline(0x04060C);
        glow(c, 64, g - 44, 56, 0x58FFB0, 0.6);
        master(c, E, "landmark_master", 4); save(c, E, "tree", 2);
    }

    static void drawProps() throws Exception {
        { Cv c = new Cv(64, 64); for (int i = 0; i < 6; i++) { int x = 6 + i * 10; c.rect(x, 24, 3, 37, 0x1E2A3C); c.rect(x, 24, 1, 37, 0x52667F); c.poly(0x1E2A3C, x - 1, 24, x + 1, 14, x + 4, 24); c.poly(0x52667F, x - 1, 24, x + 1, 14, x + 1, 24); }
          c.rect(4, 32, 56, 3, 0x1E2A3C); c.rect(4, 48, 56, 3, 0x1E2A3C); c.rect(4, 32, 56, 1, 0x52667F); c.rect(4, 48, 56, 1, 0x52667F); c.outline(0x04060C); save(c, E, "props/iron_fence", 1); }
        { Cv c = new Cv(64, 64); Random r = rnd(2); deadTree(c, 32, 61, 17, -Math.PI / 2, 5, 3, 0x2A3850, r); c.rim(0x6A8CB8, 0.45); c.outline(0x04060C); save(c, E, "props/dead_tree_small", 1); }
        { Cv c = new Cv(64, 64); Random r = rnd(3);
          for (int i = 0; i < 8; i++) { int x = 12 + r.nextInt(40), y = 58 + r.nextInt(3); c.line(x, y, x + 8 + r.nextInt(8), y - 1 + r.nextInt(3), 0xC8C0A8, 2); }
          int[][] sk = { { 22, 50 }, { 38, 44 }, { 46, 54 } };
          for (int[] s : sk) { c.blob(s[0], s[1], 7, 6, ramp(4, 0xF0EAD8, 0xCFC6AC, 0x9A917C, 0x6A6252), -0.5, -0.7); c.rect(s[0] - 4, s[1] - 1, 3, 3, 0x0A1220); c.rect(s[0] + 1, s[1] - 1, 3, 3, 0x0A1220); c.rect(s[0] - 2, s[1] + 4, 5, 2, 0xCFC6AC); }
          c.outline(0x04060C); save(c, E, "props/skull_pile", 1); }
        { Cv c = new Cv(64, 64); c.ellipse(32, 60, 18, 3, 0x1E2A3C);
          for (int i = 0; i < 3; i++) { int x = 18 + i * 14, h = 14 + (i % 2) * 8; c.rect(x - 3, 60 - h, 6, h, 0xE8E0C8); c.rect(x - 3, 60 - h, 2, h, 0xFFFFFF); c.rect(x + 1, 60 - h, 2, h, 0xB0A88C); c.rect(x - 4, 60 - h + 4, 2, 4, 0xE8E0C8);
            c.poly(0xFFC040, x - 2, 60 - h, x, 60 - h - 9, x + 2, 60 - h); c.set(x, 60 - h - 3, 0xFFF4B0); }
          c.outline(0x04060C); glow(c, 32, 40, 26, 0xFFB050, 0.4); save(c, E, "props/candles", 1); }
        { Cv c = new Cv(64, 64); int[] wd = ramp(4, 0x8A6A50, 0x6A4A38, 0x4A3226, 0x2A1C16);
          c.poly(wd[1], 8, 58, 14, 34, 50, 34, 58, 58); c.poly(wd[0], 8, 58, 14, 34, 32, 34, 30, 58); c.poly(wd[3], 40, 58, 44, 36, 50, 34, 58, 58);
          c.poly(wd[2], 14, 34, 22, 26, 58, 30, 50, 34); c.rect(30, 40, 2, 14, 0xC8B890); c.rect(26, 44, 10, 2, 0xC8B890); c.rect(46, 30, 12, 3, 0x04060C);
          c.outline(0x04060C); save(c, E, "props/coffin", 1); }
        { Cv c = new Cv(64, 64); c.rect(30, 16, 3, 45, 0x1C2638); c.rect(30, 16, 1, 45, 0x52667F); c.rect(24, 12, 16, 4, 0x1C2638); c.rect(22, 58, 20, 4, 0x1C2638);
          c.rect(40, 14, 2, 8, 0x1C2638); c.blob(41, 28, 6, 8, ramp(3, 0xE0FFE8, 0x58FFB0, 0x28B070), 0, -0.4); c.rect(36, 36, 10, 2, 0x1C2638); c.rect(36, 18, 10, 2, 0x1C2638);
          c.outline(0x04060C); glow(c, 41, 28, 22, 0x58FFB0, 0.5); save(c, E, "props/lantern_post", 1); }
        { Cv c = new Cv(64, 64); for (int k = 1; k <= 5; k++) c.line(32, 2, 32 - k * 6, 2 + k * 8, 0xC8D8E8, 1);
          for (int k = 1; k <= 5; k++) c.line(32, 2, 32 + k * 6, 2 + k * 8, 0xC8D8E8, 1); c.line(32, 2, 32, 48, 0xC8D8E8, 1);
          for (int k = 1; k <= 4; k++) { int w = k * 6, y = 2 + k * 9; c.line(32 - w, y, 32 + w, y, 0xA8B8CC, 1); }
          c.blob(32, 30, 2, 2, ramp(2, 0x28303C, 0x10141C), 0, 0); c.rect(4, 0, 56, 2, 0x2A3850); save(c, E, "props/hanging_cobweb", 1); }
        { Cv c = new Cv(64, 64); int[] bn = { 0xF0EAD8, 0xCFC6AC, 0x9A917C };                                         // a skeletal hand reaching out of the ground
          c.poly(0x241A18, 10, 61, 16, 54, 48, 54, 54, 61);
          c.rect(26, 34, 5, 22, bn[1]); c.rect(26, 34, 2, 22, bn[0]);
          for (int i = 0; i < 4; i++) { int fx = 22 + i * 5, fh = 12 + (i % 2) * 4; c.rect(fx, 32 - fh + 10, 3, fh, bn[1]); c.rect(fx, 32 - fh + 10, 1, fh, bn[0]); c.rect(fx, 32 - fh + 10, 3, 2, bn[0]); if (i % 2 == 0) c.rect(fx - 1, 32 - fh + 14, 1, 2, bn[2]); }
          c.rect(40, 36, 3, 9, bn[1]); c.rect(24, 30, 18, 5, bn[1]); c.rect(24, 30, 18, 1, bn[0]); c.outline(0x04060C); save(c, E, "props/bony_hand", 1); }
        { Cv c = new Cv(64, 64); c.rect(30, 20, 4, 41, 0x2A3850); c.rect(30, 20, 1, 41, 0x6A8CB8); c.rect(20, 26, 24, 4, 0x2A3850); c.rect(20, 26, 24, 1, 0x6A8CB8);
          c.ellipse(28, 17, 6, 5, 0x0A0E18); c.poly(0x0A0E18, 22, 17, 17, 21, 24, 20); c.poly(0x0A0E18, 33, 17, 40, 20, 36, 22); c.poly(0x1A2230, 30, 14, 36, 16, 30, 18); c.rect(26, 15, 2, 2, 0xFF3030); c.poly(0x4A4A30, 22, 17, 17, 16, 22, 19);
          c.outline(0x04060C); save(c, E, "props/crow_cross", 1); }
        { Cv c = new Cv(64, 64); Random r = rnd(7); c.rect(4, 0, 56, 4, 0x2A3850); c.tube(8, 4, 54, 34, 6, 5, 2, 0x2A3850); for (int i = 0; i < 5; i++) c.line(14 + i * 9, 8 + i * 5, 12 + i * 9, 22 + r.nextInt(14), 0x2A3850, 1);
          c.rim(0x6A8CB8, 0.4); c.outline(0x04060C); save(c, E, "props/hanging_branch", 1); }
    }
}

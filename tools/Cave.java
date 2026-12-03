package sugilanon.tools;

import java.util.Random;

import static sugilanon.tools.Cv.*;
import static sugilanon.tools.EnvArtist.*;

/** The crystal cave (level 2): deep indigo caverns, an underground lake, light shafts, glowing crystals and glowing teal moss. */
final class Cave {
    private Cave() { }

    static final String E = "cave";
    static final int[][] PAL = { { 0xB8F8FF, 0x58C8F0, 0x2C78B8, 0x184878 }, { 0xF0C8FF, 0xB478F0, 0x7048C0, 0x3C2880 }, { 0xFFC8EC, 0xF068B8, 0xA83888, 0x5C2060 } };

    static void make() throws Exception {
        far(); mid(); near(); landmark(); drawProps();
        props(E, "crystal_cyan low", "crystal_violet low", "crystal_pink low", "crystal_garden low", "glow_mushrooms low", "ore_rock low", "puddle low", "stalagmite low", "stalagmite_small low", "cave_fern low",
                "stalactite hang", "stalactite_small hang", "hanging_crystals hang", "hanging_roots hang");
    }

    /** A faceted crystal with a glow: left face light, right face dark, bright edge. */
    static void crystal(Cv c, int cx, int base, int w, int h, int tilt, int[] pal) {
        int hw = w / 2, sh = base - (int) (h * 0.72), tipX = cx + tilt;
        c.poly(pal[1], cx - hw, base, cx - hw, sh, tipX, base - h, cx + hw, sh, cx + hw, base);
        c.poly(pal[0], cx - hw, base, cx - hw, sh, tipX, base - h, cx - 1, sh + 3, cx - 1, base);
        c.poly(pal[2], cx + 1, base, cx + 1, sh + 3, tipX, base - h, cx + hw, sh, cx + hw, base);
        c.poly(pal[3], cx + hw - 1, base, cx + hw - 1, sh + 1, tipX + 1, base - h + 2, cx + hw, sh, cx + hw, base);
        c.rect(cx - hw + 1, sh + 3, 1, Math.max(2, (int) (h * 0.35)), 0xFFFFFF); c.set(tipX - 1, base - h + 4, 0xFFFFFF);
        c.set(tipX, base - h, 0xFFFFFF);
    }

    static void far() throws Exception {
        Cv c = new Cv(512, 288);
        skyGradient(c, 0, 288, new int[] { 0x0A0820, 0x161038, 0x22184E, 0x30206A, 0x3C2A80 });
        ridge(c, 200, 90, 0.011, 41, ramp(10, 0x34286E, 0x241C54, 0x181240), 0x7A68D8, false);
        Random r = rnd(42);
        for (int i = 0; i < 12; i++) crystal(c, 20 + i * 42 + r.nextInt(18), 190 + r.nextInt(30), 7 + r.nextInt(4), 18 + r.nextInt(24), r.nextInt(5) - 2, PAL[i % 3]);
        ridge(c, 236, 64, 0.02, 43, ramp(10, 0x2A2060, 0x1C1648, 0x120E30), 0x5A48B8, false);
        for (int i = 0; i < 14; i++) crystal(c, 10 + i * 38 + r.nextInt(14), 232 + r.nextInt(18), 9 + r.nextInt(4), 22 + r.nextInt(30), r.nextInt(5) - 2, PAL[(i + 1) % 3]);
        for (int k = 0; k < 4; k++) for (int y = 0; y < 230; y++) for (int x = 0; x < 512; x++) {      // slanting beams of light from cracks in the ceiling
            double u = x - y * 0.45 - (60 + k * 120), f = 1 - Math.abs(u) / 22.0;
            if (f > 0 && f * (1 - y / 260.0) > bayer(x, y) * 0.35 && c.solid(x, y)) c.set(x, y, mix(c.get(x, y) & 0xFFFFFF, 0x9AD8FF, 0.45));
        }
        for (int y = 244; y < 288; y++) for (int x = 0; x < 512; x++) {                               // the underground lake: dark water with glowing reflections
            double t = (y - 244) / 44.0;
            int col = dither(ramp(8, 0x1C1860, 0x100C3C, 0x0A0826), t, x, y);
            double wave = Math.sin(x * 0.19 + y * 1.3) + Math.sin(x * 0.07 - y * 0.9);
            if (wave > 1.55 && ((x / 6 + y) % 5 == 0)) col = (y % 3 == 0) ? 0x9AF0FF : 0xC8A0FF;
            c.set(x, y, col);
        }
        for (int i = 0; i < 160; i++) c.set(r.nextInt(512), r.nextInt(236), i % 3 == 0 ? 0x9CF0FF : 0xE0B0FF);
        master(c, E, "background_far_master", 2); save(c, E, "bg/far", 2);
    }

    static void mid() throws Exception {
        Cv c = new Cv(512, 288);
        Random r = rnd(51);
        int[] rock = ramp(6, 0x544E94, 0x3E3878, 0x2C285C, 0x1E1A44);
        for (int i = 0; i < 9; i++) {                                                                    // columns that join the floor and ceiling, and tall stalagmites
            int x = 30 + i * 56 + r.nextInt(26), w = 14 + r.nextInt(14), h = 70 + r.nextInt(100);
            c.poly(rock[2], x - w, 288, x - w / 2, 288 - h + 14, x + r.nextInt(5) - 2, 288 - h, x + w / 2, 288 - h + 14, x + w, 288);
            c.poly(rock[0], x - w, 288, x - w / 2, 288 - h + 14, x + r.nextInt(5) - 2, 288 - h, x - 2, 288 - h + 30, x - 2, 288);
            c.poly(rock[4], x + w - 3, 288, x + w / 2 - 1, 288 - h + 14, x + w / 2 + 2, 288 - h + 16, x + w, 288);
            int hx = 10 + i * 56 + r.nextInt(30), hh = 50 + r.nextInt(90), hw = 14 + r.nextInt(14);
            c.poly(rock[2], hx - hw, 0, hx + hw, 0, hx + r.nextInt(5) - 2, hh);
            c.poly(rock[0], hx - hw, 0, hx - 2, 0, hx, hh);
            c.poly(rock[4], hx + hw - 4, 0, hx + hw, 0, hx + 2, hh - 4);
        }
        for (int i = 0; i < 7; i++) crystal(c, 24 + i * 76 + r.nextInt(30), 288, 11 + r.nextInt(5), 36 + r.nextInt(30), r.nextInt(5) - 2, PAL[i % 3]);
        c.outline(0x0A0618);
        master(c, E, "background_mid_master", 2); save(c, E, "bg/mid", 2);
    }

    static void near() throws Exception {
        Cv c = new Cv(512, 288);
        Random r = rnd(61);
        int[] rock = ramp(5, 0x3E3878, 0x2C285C, 0x1C1A44, 0x100E2C);
        for (int side = 0; side < 2; side++) for (int k = 0; k < 5; k++) {
            int x = side == 0 ? 8 + k * 22 : 503 - k * 22, hh = 70 - k * 11 + r.nextInt(12), hw = 14 - k;
            c.poly(rock[1], x - hw, 0, x + hw, 0, x + r.nextInt(5) - 2, hh); c.poly(rock[0], x - hw, 0, x - 2, 0, x, hh); c.poly(rock[3], x + hw - 4, 0, x + hw, 0, x + 2, hh - 4);
        }
        crystal(c, 14, 288, 14, 54, -2, PAL[0]); crystal(c, 36, 288, 10, 34, 1, PAL[1]); crystal(c, 498, 288, 14, 58, 2, PAL[2]); crystal(c, 476, 288, 10, 36, -1, PAL[0]);
        c.outline(0x0A0618);
        master(c, E, "background_near_master", 2); save(c, E, "bg/near", 2);
    }

    static void landmark() throws Exception {
        Cv c = new Cv(128, 160);
        int g = 154;
        c.poly(0x3A3470, 6, g, 18, g - 14, 110, g - 14, 122, g);
        c.poly(0x2C2858, 6, g, 14, g - 6, 114, g - 6, 122, g);
        int[] xs = { 36, 96, 18, 110, 52, 80, 64 }, hs = { 70, 78, 40, 46, 108, 118, 146 }, ws = { 22, 24, 16, 16, 28, 30, 34 };
        for (int i = 0; i < xs.length; i++) crystal(c, xs[i], g - 10 - (i % 2) * 3, ws[i], hs[i], (i - 3) * 2 / 2, PAL[i % 3]);
        for (int i = 0; i < 30; i++) c.set(14 + (i * 37) % 100, 30 + (i * 53) % 110, 0xFFFFFF);
        c.outline(0x0A0618);
        glow(c, 64, 80, 70, 0x9AE8FF, 0.5);
        master(c, E, "landmark_master", 4); save(c, E, "tree", 2);
    }

    static void drawProps() throws Exception {
        for (int i = 0; i < 3; i++) { Cv c = new Cv(64, 64); Random r = rnd(70 + i); c.ellipse(32, 58, 22, 5, 0x2A2850);
            for (int k = 0; k < 4; k++) crystal(c, 14 + k * 11 + r.nextInt(3), 59 - r.nextInt(3), 8 + r.nextInt(5), 16 + r.nextInt(28) + (k == 1 ? 8 : 0), r.nextInt(5) - 2, PAL[i]);
            c.outline(0x0A0618); save(c, E, i == 0 ? "props/crystal_cyan" : i == 1 ? "props/crystal_violet" : "props/crystal_pink", 1); }
        { Cv c = new Cv(64, 64); Random r = rnd(74); c.ellipse(32, 58, 26, 5, 0x2A2850);
          for (int k = 0; k < 6; k++) crystal(c, 8 + k * 9, 59, 8 + r.nextInt(3), 14 + r.nextInt(26), r.nextInt(5) - 2, PAL[k % 3]);
          c.outline(0x0A0618); save(c, E, "props/crystal_garden", 1); }
        { Cv c = new Cv(64, 64); int[] cap = ramp(4, 0xC8FFF8, 0x58E8D8, 0x28A0B0, 0x186070);
          for (int i = 0; i < 3; i++) { int x = 16 + i * 16, h = 14 + (i % 2) * 10; c.rect(x - 1, 61 - h, 3, h, 0xC0E8E8); c.blob(x, 61 - h, 9 - (i % 2) * 2, 6, cap, -0.5, -0.8); c.set(x - 3, 61 - h - 1, 0xFFFFFF); c.set(x + 2, 61 - h, 0xFFFFFF); }
          c.outline(0x0A1828); glow(c, 32, 40, 30, 0x78F0E0, 0.35); save(c, E, "props/glow_mushrooms", 1); }
        { Cv c = new Cv(64, 64); int[] st = ramp(5, 0x8088B8, 0x5E6896, 0x464E78, 0x2C3254);
          c.blob(32, 48, 24, 14, st, -0.6, -0.8); crystal(c, 24, 46, 7, 20, -1, PAL[0]); crystal(c, 38, 48, 8, 26, 2, PAL[1]); crystal(c, 46, 50, 6, 14, 1, PAL[2]);
          c.outline(0x0A0618); save(c, E, "props/ore_rock", 1); }
        { Cv c = new Cv(64, 64); c.ellipse(32, 57, 24, 5, 0x0C0A30); c.ellipse(32, 57, 20, 3, 0x1C2C78); c.line(16, 57, 48, 57, 0x58C8F0, 1); c.line(22, 55, 40, 55, 0x9AF0FF, 1); c.set(30, 54, 0xFFFFFF);
          c.outline(0x0A0618); save(c, E, "props/puddle", 1); }
        { Cv c = new Cv(64, 64); for (int i = 0; i < 7; i++) { double a = -2.4 + i * 0.55; for (int k = 0; k < 26; k++) { double u = k / 26.0; int x = (int) (32 + Math.cos(a) * k * 0.95), y = (int) (60 - Math.sin(-a) * k * 0.2 - k * 0.9 + u * u * 14); c.set(x, y, k > 18 ? 0x9CFFE8 : k > 8 ? 0x38D8B8 : 0x1C8A90); c.set(x, y + 1, 0x146068); } }
          c.outline(0x0A1828); save(c, E, "props/cave_fern", 1); }
        { Cv c = new Cv(64, 64); for (int i = 0; i < 3; i++) { int x = 18 + i * 14, h = 30 - (i % 2) * 10; Cv t = new Cv(64, 64); crystal(t, x, 60, 9, h, 0, PAL[i]); Cv f = new Cv(64, 64); for (int y = 0; y < 64; y++) for (int xx = 0; xx < 64; xx++) if (t.solid(xx, y)) f.set(xx, 63 - y + 0, t.get(xx, y) & 0xFFFFFF); c.paste(f, 0, 0); }
          c.rect(8, 0, 48, 6, 0x3E3878); c.rect(8, 0, 48, 2, 0x544E94); Cv shift = new Cv(64, 64); for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if (c.solid(x, y)) shift.set(x, Math.min(63, y), c.get(x, y) & 0xFFFFFF);
          shift.outline(0x0A0618); save(shift, E, "props/hanging_crystals", 1); }
        { Cv c = new Cv(64, 64); c.poly(0x56547E, 22, 2, 42, 2, 32, 40); c.poly(0x7A78A8, 22, 2, 31, 2, 32, 40); c.poly(0x343458, 38, 2, 42, 2, 33, 36); c.outline(0x0A0618); save(c, E, "props/stalactite", 1); }
        { Cv c = new Cv(64, 64); c.poly(0x56547E, 26, 2, 38, 2, 32, 28); c.poly(0x7A78A8, 26, 2, 32, 2, 32, 28); c.outline(0x0A0618); save(c, E, "props/stalactite_small", 1); }
        { Cv c = new Cv(64, 64); c.poly(0x464E78, 22, 61, 32, 22, 42, 61); c.poly(0x7E88B8, 22, 61, 32, 22, 31, 61); c.poly(0x2C3254, 38, 61, 33, 30, 42, 61); c.outline(0x0A0618); save(c, E, "props/stalagmite", 1); }
        { Cv c = new Cv(64, 64); c.poly(0x464E78, 25, 61, 32, 36, 39, 61); c.poly(0x7E88B8, 25, 61, 32, 36, 31, 61); c.outline(0x0A0618); save(c, E, "props/stalagmite_small", 1); }
    }
}

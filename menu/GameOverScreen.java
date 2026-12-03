package sugilanon.menu;

import sugilanon.art.*;
import sugilanon.core.*;
import sugilanon.world.World;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

/**
 * THE GAME-OVER SCREEN, made from the game's own story: the forest goes quiet and cold, the hero lies in the grass beside a single
 * candle, and the DWENDE of the area, the little trickster who guards the forest, speaks to him in a carved dialogue box, so a defeat feels like a
 * moment of the folk tale and not a "you died" slab. Entrances are staggered by the age in frames:
 * the world dims, the title appears, the candle is lit, the dwende pops in and speaks (typed letter by letter), then the choices appear.
 */
public final class GameOverScreen {
    private static final int VIEW_W = World.VIEW_W, VIEW_H = World.VIEW_H;
    private static final Color BONE = new Color(236, 226, 200), BLOOD = new Color(196, 36, 48);

    /** What the dwende says, by the area where the hero fell (he teases a little, but he is on the hero's side). */
    private static final String[] DWENDE = {
        "Hehe, down already, bata? Even I tripped over my own mushroom house the first night. Up you get!",
        "The engkanto tricked you, bata! Do not follow their lights, follow the fireflies instead.",
        "Careful in the dark, bata. Count the drips, and the cave will tell you where to step.",
        "Psst, the dead only shout because they are lonely. Throw some holy water and walk on, bata!",
        "The Tikbalang cheats with the road, bata. Keep to the ledges and let his tricks fall flat.",
        "The Kapre hides behind smoke, bata, because he fears your eyes. Open them wide and try again!"
    };

    private GameOverScreen() { }

    private static double ease(double t) { t = Math.max(0, Math.min(1, t)); return 1 - Math.pow(1 - t, 3); }
    private static double part(long age, int start, int len) { return ease((age - start) / (double) len); }
    private static void rect(Graphics2D g, Color c, double x, double y, double w, double h) { g.setColor(c); g.fill(new Rectangle2D.Double(x, y, w, h)); }
    private static int hash(int x, int y) { int h = x * 73856093 ^ y * 19349663; h ^= h >>> 13; h *= 0x5bd1e995; return (h ^ (h >>> 15)) & 0x7fffffff; }

    private static void alpha(Graphics2D g, double a) { g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, a)))); }

    /** Draws the whole screen. age = frames since the hero fell. */
    public static void draw(Graphics2D g, long age, long tick, Gender hero, int area, String areaName, int level) {
        Composite oc = g.getComposite();
        double cx = VIEW_W / 2.0;

        // ---- the world goes cold and quiet (a deep blue-green night, not a red slab), edges darker
        double dim = part(age, 0, 45);
        g.setColor(new Color(4, 12, 18, (int) (196 * dim)));
        g.fill(new Rectangle2D.Double(0, 0, VIEW_W, VIEW_H));
        g.setPaint(new java.awt.RadialGradientPaint((float) cx, 108f, 200f, new float[] { 0f, 1f },
                new Color[] { new Color(20, 70, 70, 0), new Color(0, 0, 0, (int) (210 * dim)) }));
        g.fill(new Rectangle2D.Double(0, 0, VIEW_W, VIEW_H));
        g.setPaint(null);

        // ---- fireflies drifting over the quiet forest
        for (int i = 0; i < 18; i++) {
            int h = hash(i, 5);
            double x = (h % VIEW_W) + Math.sin(tick * 0.02 + i) * 6, y = 30 + (h / 7) % 110 + Math.cos(tick * 0.017 + i * 2) * 5;
            double tw = 0.5 + 0.5 * Math.sin(tick * 0.07 + i * 1.7);
            rect(g, new Color(210, 240, 140, (int) (150 * tw * dim)), x, y, 1, 1);
        }

        // ---- the title: bone-white, a blood-red batek line under it, and the story-line in small letters
        double tp = part(age, 18, 30);
        if (tp > 0) {
            alpha(g, tp);
            String title = hero.getLabel().toUpperCase() + " HAS FALLEN";
            double ty = 17 - (1 - tp) * 6;
            MenuFont.drawCentered(g, title, cx + 0.8, ty + 1.2, 2.0, new Color(10, 0, 4), new Color(0, 0, 0, 0), 1.8);
            MenuFont.drawCentered(g, title, cx, ty, 2.0, BONE, new Color(70, 6, 12), 1.8);
            double w = MenuFont.width(title, 2.0, 1.8) * tp;
            UiKit.batek(g, cx - w / 2, ty + 18, w, 1.8, new Color(176, 28, 40, 230));
            rect(g, new Color(168, 120, 58, 200), cx - w / 2, ty + 20.4, w, 0.6);
            String where = (area == 0 ? "TUTORIAL" : "AREA " + area) + "  -  " + areaName.toUpperCase() + "  -  LV " + level;
            MenuFont.drawCentered(g, where, cx, ty + 24, 0.6, new Color(150, 170, 160), MenuStyle.TEXT_SHADOW, 1.4);
            g.setComposite(oc);
        }

        // ---- the scene: the hero lying in the grass, a candle burning beside, the dwende watching
        double ground = 101;
        double sp = part(age, 30, 30);
        if (sp > 0) {
            alpha(g, sp);
            // grass and soft light pool
            g.setPaint(new java.awt.RadialGradientPaint(86f, (float) ground, 56f, new float[] { 0f, 1f }, new Color[] { new Color(255, 190, 90, (int) (70 * sp)), new Color(255, 190, 90, 0) }));
            g.fill(new Ellipse2D.Double(30, ground - 28, 112, 56));
            g.setPaint(null);
            rect(g, new Color(0, 0, 0, 120), 40, ground - 0.5, 92, 3);
            for (int i = 0; i < 40; i++) {                                                           // blades of grass along the ground
                int h = hash(i, 11); double gx = 34 + h % 104, gh = 2 + (h / 9) % 4, sway = Math.sin(tick * 0.04 + i) * 0.4;
                rect(g, new Color(42 + h % 20, 90 + h % 40, 52, 220), gx + sway, ground - gh, 0.8, gh);
            }
            // the hero, lying down (the last picture of his fall)
            HeroSheet sheet = SpriteBank.heroSheet(hero);
            Sprite body = SpriteBank.player(hero, 0);
            double sc = 2.0;
            if (sheet != null) {
                int frame = sheet.getDeath() + sheet.getDeathCount() - 1;
                body.draw(g, 70 - 8 * sc, ground - 16 * sc + 1.4, frame, true, false, sc);
            } else {
                java.awt.geom.AffineTransform keep = g.getTransform();
                g.rotate(-Math.PI / 2, 80, ground - 4);
                body.draw(g, 80 - 8 * sc, ground - 16 * sc + 6, 0, true, false, sc);
                g.setTransform(keep);
            }
            // the candle: a small wax stump, a flickering pixel flame and its glow
            double kx = 112, flick = Math.sin(tick * 0.3) * 0.4 + Math.sin(tick * 0.11) * 0.3;
            rect(g, new Color(0, 0, 0, 120), kx - 3, ground - 0.4, 6, 1.2);
            rect(g, new Color(232, 220, 190), kx - 1.4, ground - 7, 2.8, 7);
            rect(g, new Color(180, 160, 130), kx + 0.6, ground - 7, 0.8, 7);
            rect(g, new Color(60, 40, 30), kx - 0.2, ground - 8.4, 0.4, 1.4);
            g.setPaint(new java.awt.RadialGradientPaint((float) kx, (float) (ground - 11), 16f, new float[] { 0f, 1f }, new Color[] { new Color(255, 190, 80, (int) (120 * sp)), new Color(255, 190, 80, 0) }));
            g.fill(new Ellipse2D.Double(kx - 16, ground - 27, 32, 32));
            g.setPaint(null);
            rect(g, new Color(255, 150, 40), kx - 0.9 + flick * 0.3, ground - 11.2, 1.8, 3);
            rect(g, new Color(255, 214, 110), kx - 0.5 + flick * 0.3, ground - 10.4, 1.0, 2);
            rect(g, new Color(255, 250, 220), kx - 0.2 + flick * 0.3, ground - 9.6, 0.5, 1);
            g.setComposite(oc);
        }

        // ---- the dwende stands on the right and speaks with his happy animation
        double lp = part(age, 64, 30);
        if (lp > 0) {
            alpha(g, lp);
            CreatureSheet cs = CreatureSheet.get("Duwende");
            String said = DWENDE[Math.floorMod(area, DWENDE.length)];
            int shown = (int) Math.max(0, Math.min(said.length(), (age - 96) * 0.9));
            boolean typing = shown < said.length();
            if (cs != null) {
                CreatureSheet.Clip c = cs.clip(typing ? "happy" : "idle");
                int frame = c.loop ? c.frameAt((int) tick) : c.frameAt((int) (tick % 40));
                double sc = 3.4, lx = 240, top = ground - 16 * sc + cs.getFootPadUnits() * sc + (typing ? -Math.abs(Math.sin(tick * 0.4)) * 0.8 : 0);
                rect(g, new Color(0, 0, 0, 110), lx - 14, ground - 0.8, 28, 2.4);
                cs.getSprite().draw(g, lx - 8 * sc, top, frame, false, false, sc);
            }
            g.setComposite(oc);

            // her words, in the same carved box the story scenes use, with a little speech tail pointing at her
            double bx = 38, by = 108, bw = 244, bh = 25;
            alpha(g, lp);
            UiKit.frame(g, bx, by, bw, bh, false);
            MenuFont.draw(g, "DWENDE", bx + 6, by + 3.4, 0.62, new Color(255, 214, 120), 1.3);
            rect(g, new Color(255, 214, 120, 120), bx + 6, by + 9.6, 22, 0.5);
            java.util.List<String> lines = wrap(said.substring(0, shown), 49);
            double ly = by + 5.6;
            for (String ln : lines) { MenuFont.draw(g, ln, bx + 34, ly, 0.66, new Color(240, 232, 214), 1.2); ly += 7.2; }
            if (!typing && (tick / 22) % 2 == 0) rect(g, new Color(255, 214, 120), bx + bw - 10, by + bh - 7, 2.4, 2.4);        // the "go on" blink
            g.setComposite(oc);
        }

        // ---- the choices: two carved planks, the first one selected and breathing
        double bp = part(age, 128, 22);
        if (bp > 0) {
            double bw = 112, bh = 15, by = 144 + (1 - bp) * 8, x1 = cx - bw - 5, x2 = cx + 5;
            alpha(g, bp);
            if (bp > 0.6) { sugilanon.core.Pointer.key(x1, by, bw, bh, KeyEvent.VK_ENTER); sugilanon.core.Pointer.key(x2, by, bw, bh, KeyEvent.VK_ESCAPE); }
            UiKit.plank(g, x1, by, bw, bh, true, true, tick);
            UiKit.plank(g, x2, by, bw, bh, false, true, tick);
            UiKit.keycap(g, x1 + 5, by + 4.2, "ENTER", 0.55);
            UiKit.keycap(g, x2 + 5, by + 4.2, "ESC", 0.55);
            double blink = 0.82 + 0.18 * Math.sin(tick * 0.1);
            MenuFont.drawCentered(g, "TRY AGAIN", x1 + bw / 2 + 12, by + 4.4, 0.85, new Color(255, 214, 120, (int) (255 * blink)), MenuStyle.TEXT_SHADOW, 1.4);
            MenuFont.drawCentered(g, "MAIN MENU", x2 + bw / 2 + 8, by + 4.4, 0.85, new Color(220, 212, 196), MenuStyle.TEXT_SHADOW, 1.4);
            g.setComposite(oc);
        }
    }

    private static java.util.List<String> wrap(String text, int maxChars) {
        java.util.List<String> out = new java.util.ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String w : text.split(" ")) {
            if (cur.length() > 0 && cur.length() + w.length() + 1 > maxChars) { out.add(cur.toString()); cur.setLength(0); }
            if (cur.length() > 0) cur.append(' ');
            cur.append(w);
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }
}

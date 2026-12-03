package sugilanon.core;

import sugilanon.world.*;
import sugilanon.enemy.*;
import sugilanon.player.*;
import sugilanon.art.*;
import sugilanon.menu.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * THE HEADS-UP DISPLAY. Small, quiet and made of pictures instead of sentences: pixel hearts, a mana bar, an XP bar, little
 * item slots with ammo counts and cooldown shades, potion counts, a boss bar and one tiny tip at a time in the tutorial.
 * There are no key letters on screen (the controls are in the pause menu). Every number eases toward its new value, so
 * nothing ever jumps.
 */
public final class Hud {
    private static final int VIEW_W = World.VIEW_W, VIEW_H = World.VIEW_H;
    private static final String[] HEART = { ".##.##.", "#######", "#######", ".#####.", "..###..", "...#..." };

    private double hpShown = -1, manaShown = -1, xpShown = -1, bossShown = -1;
    private String notice = "";
    private Color noticeColor = Color.WHITE;
    private int noticeTimer;

    public Hud() {
        EventBus.get().subscribe(EventBus.GameEvent.PORTAL_OPENED, o -> notify("THE PORTAL IS OPEN", new Color(206, 160, 255)));       // OBSERVER
    }

    // ================================================================== helpers
    private static Color a(Color c, double alpha) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.max(0, Math.min(255, c.getAlpha() * alpha))); }

    private static void rect(Graphics2D g, Color c, double x, double y, double w, double h) { g.setColor(c); g.fill(new Rectangle2D.Double(x, y, w, h)); }

    private static void text(Graphics2D g, String s, double x, double y, double ps, Color c) {
        MenuFont.draw(g, s, x + ps * 0.9, y + ps * 0.9, ps, new Color(0, 0, 0, Math.min(200, c.getAlpha())), 1.3);
        MenuFont.draw(g, s, x, y, ps, c, 1.3);
    }

    private static void centered(Graphics2D g, String s, double cx, double y, double ps, Color c) { text(g, s, cx - MenuFont.width(s, ps, 1.3) / 2, y, ps, c); }

    private static double ease(double shown, double target, double speed) { return shown < 0 ? target : shown + (target - shown) * speed; }

    private static void bar(Graphics2D g, double x, double y, double w, double h, double frac, Color dark, Color mid, Color light) {
        UiKit.barFrame(g, x, y, w, h);                                              // bevelled bronze frame with jewelled end caps
        for (double k = 0; k < h; k += 0.4) {                                       // the empty trough: deep, a little lighter toward the bottom
            double t = k / h;
            rect(g, mix(mix(dark, Color.BLACK, 0.45), dark, t), x, y + k, w, 0.45);
        }
        double fw = w * Math.max(0, Math.min(1, frac));
        if (fw > 0.3) {
            for (double k = 0; k < h; k += 0.4) {                                   // the liquid: bright on top, rich in the middle, dark at the bottom
                double t = k / h;
                Color c = t < 0.35 ? mix(light, mid, t / 0.35) : mix(mid, dark, (t - 0.35) / 0.65 * 0.7);
                rect(g, c, x, y + k, fw, 0.45);
            }
            rect(g, new Color(255, 255, 255, 110), x, y + 0.2, fw, Math.max(0.35, h * 0.14));       // glossy highlight
            rect(g, new Color(255, 255, 255, 190), Math.max(x, x + fw - 0.7), y, 0.7, h);          // the bright edge of the liquid
        }
        for (int i = 1; i < 4; i++) rect(g, new Color(0, 0, 0, 110), x + w * i / 4.0 - 0.2, y, 0.4, h);     // carved tick marks
        rect(g, new Color(0, 0, 0, 90), x, y, w, 0.5);                                // inner shadow under the top frame
    }

    private static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t), (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private static void drawHeart(Graphics2D g, double x, double y, boolean full, double alpha, boolean glint) {
        alpha = Math.max(0, Math.min(1, alpha));                       // (losing several hearts at once made this larger than 1 and crashed)
        int rows = HEART.length;
        for (int r = -1; r <= rows; r++)                                // 1: soft shadow and a dark outline round the shape
            for (int c = -1; c <= 7; c++) {
                boolean in = cell(r, c);
                if (in) { rect(g, new Color(0, 0, 0, (int) (110 * alpha)), x + c + 0.8, y + r + 0.9, 1, 1); continue; }
                boolean edge = false;
                for (int dr = -1; dr <= 1 && !edge; dr++) for (int dc = -1; dc <= 1 && !edge; dc++) edge = cell(r + dr, c + dc);
                if (edge) rect(g, a(new Color(20, 6, 10), alpha), x + c, y + r, 1, 1);
            }
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < 7; c++) {
                if (!cell(r, c)) continue;
                Color col;
                if (full) col = r == 0 ? new Color(255, 120, 132) : r == 1 ? new Color(238, 62, 80) : r < 4 ? new Color(214, 36, 58) : new Color(150, 18, 40);
                else col = r < 2 ? new Color(66, 38, 48) : new Color(46, 26, 36);
                if (full && c == 6 || full && r >= 3 && c >= 5) col = mix(col, new Color(110, 10, 30), 0.4);   // shaded right side
                rect(g, a(col, alpha), x + c, y + r, 1, 1);
            }
        if (full) { rect(g, a(new Color(255, 235, 235), alpha), x + 1, y + 1, 1, 1); rect(g, a(new Color(255, 190, 196), alpha), x + 2, y + 0, 1, 1); }
        if (glint) rect(g, new Color(255, 255, 255, 120), x + 1, y + 1, 1, 1);
    }

    private static boolean cell(int r, int c) { return r >= 0 && r < HEART.length && c >= 0 && c < 7 && HEART[r].charAt(c) == '#'; }

    private static void iconSprite(Graphics2D g, Sprite s, double cx, double cy, double fit, double alpha) {
        double k = fit / Math.max(s.getWidthUnits(), s.getHeightUnits());
        java.awt.Composite oc = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) Math.max(0.05, Math.min(1.0, alpha))));
        Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        s.draw(g, cx - s.getWidthUnits() * k / 2, cy - s.getHeightUnits() * k / 2, 0, true, false, k);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old != null ? old : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setComposite(oc);
    }

    /** A carved slot with bronze corners. */
    private static void slot(Graphics2D g, double x, double y, double size) { UiKit.slot(g, x, y, size); }

    private static java.awt.image.BufferedImage boloImg;
    private static boolean boloTried;

    /** The basic attack icon: the bolo picture, shrunk once with smoothing (44 px = 11 units) so it stays crisp and clean. */
    private static java.awt.image.BufferedImage bolo() {
        if (!boloTried) {
            boloTried = true;
            try (java.io.InputStream in = Hud.class.getResourceAsStream("/sugilanon/art/icons/bolo.png")) {
                if (in != null) {
                    java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(in);
                    java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(48, 48, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                    Graphics2D q = out.createGraphics();
                    q.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    q.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                    java.awt.Image half = src.getScaledInstance(48, 48, java.awt.Image.SCALE_AREA_AVERAGING);
                    q.drawImage(half, 0, 0, null);
                    q.dispose();
                    boloImg = out;
                }
            } catch (Exception e) { boloImg = null; }
        }
        return boloImg;
    }

    private static void swordIcon(Graphics2D g, double cx, double cy, double alpha) {
        java.awt.image.BufferedImage img = bolo();
        if (img != null) {
            java.awt.Composite oc = g.getComposite();
            g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) Math.max(0.05, Math.min(1.0, alpha))));
            Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(img, (int) Math.round((cx - 6) * 4) / 4, (int) Math.round((cy - 6) * 4) / 4, 12, 12, null);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old != null ? old : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setComposite(oc);
            return;
        }
        Path2D.Double blade = new Path2D.Double();
        blade.moveTo(cx - 3.8, cy + 3.2); blade.lineTo(cx + 3.6, cy - 4.2); blade.lineTo(cx + 4.4, cy - 3.4); blade.lineTo(cx - 3.0, cy + 4.0); blade.closePath();
        g.setColor(a(new Color(206, 216, 232), alpha));
        g.fill(blade);
        g.setColor(a(new Color(120, 70, 40), alpha));
        g.fill(new Rectangle2D.Double(cx - 4.4, cy + 2.2, 3.2, 1.2));
        g.fill(new Rectangle2D.Double(cx - 4.4, cy + 2.8, 1.2, 3));
        g.setColor(a(new Color(240, 200, 90), alpha));
        g.fill(new Rectangle2D.Double(cx - 5, cy + 1.4, 3.4, 0.9));
    }

    private static void burstIcon(Graphics2D g, double cx, double cy, double alpha) {
        g.setColor(a(new Color(160, 210, 255, 90), alpha));
        g.fill(new Ellipse2D.Double(cx - 5, cy - 5, 10, 10));
        g.setColor(a(new Color(230, 245, 255), alpha));
        for (int i = 0; i < 8; i++) {
            double an = i * Math.PI / 4;
            g.fill(new Rectangle2D.Double(cx + Math.cos(an) * 3.6 - 0.5, cy + Math.sin(an) * 3.6 - 0.5, 1.1, 1.1));
        }
        g.fill(new Ellipse2D.Double(cx - 1.8, cy - 1.8, 3.6, 3.6));
    }

    // ================================================================== the whole HUD
    public void draw(Graphics2D g, World world, boolean playing, long tick) {
        Player p = world.getPlayer();
        Object oldAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        // ---- the edges of the screen turn dark red and beat when only a little life is left
        double lifeFrac = p.getHealth() / (double) Math.max(1, p.getMaxHealth());
        if (lifeFrac <= 0.34 && p.isAlive()) UiKit.bloodEdges(g, VIEW_W, VIEW_H, Math.min(1, 0.4 + (0.34 - lifeFrac) * 1.8), tick, true);
        // ---- hearts: a lost heart lingers as a white ghost and fades
        hpShown = ease(hpShown, p.getHealth(), 0.12);
        for (int i = 0; i < p.getMaxHealth(); i++) {
            double x = 6 + i * 9, y = 6;
            boolean full = i < p.getHealth();
            if (!full && i < Math.ceil(hpShown) && hpShown - i > 0.02) {
                drawHeart(g, x, y, true, 0.4 + 0.6 * (hpShown - i), false);
                rect(g, new Color(255, 255, 255, (int) (110 * Math.max(0, Math.min(1, hpShown - i)))), x, y, 7, 6);
            } else if (full && p.getHealth() <= 1) {
                drawHeart(g, x, y + (Math.sin(tick * 0.2) > 0.6 ? -0.8 : 0), true, 1, true);                // the last heart trembles
            } else drawHeart(g, x, y, full, 1, full && i == 0);
        }
        // ---- mana and experience
        double barW = 52 + p.getMaxMana() * 0.4, y2 = 15.5;
        manaShown = ease(manaShown, p.getMana() / p.getMaxMana(), 0.12);
        bar(g, 6, y2, barW, 3.2, manaShown, new Color(14, 22, 54), new Color(56, 104, 240), new Color(130, 178, 255));
        int lo = XpTable.xpFor(p.getLevel()), hi = XpTable.xpFor(p.getLevel() + 1);
        double frac = hi > lo ? (p.getXp() - lo) / (double) (hi - lo) : 1;
        xpShown = ease(xpShown, frac, 0.1);
        bar(g, 6, y2 + 5.2, barW, 1.6, xpShown, new Color(40, 32, 8), new Color(232, 188, 50), new Color(255, 226, 120));
        {   // the level in a little bronze plate
            String lv = "LV " + p.getLevel();
            double lw = MenuFont.width(lv, 0.55, 1.3) + 4, lx = 6 + barW + 4;
            rect(g, UiKit.INK, lx - 0.6, y2 - 0.6, lw + 1.2, 7.4);
            rect(g, UiKit.BRONZE_LIGHT, lx, y2, lw, 0.5);
            rect(g, new Color(40, 28, 24), lx, y2 + 0.5, lw, 5.7);
            rect(g, UiKit.BRONZE, lx, y2 + 6.2, lw, 0.5);
            text(g, lv, lx + 2, y2 + 1.1, 0.55, new Color(246, 224, 150));
        }
        if (p.getCurse() != Player.Curse.NONE) {                                   // the dwende's curse, until the area is left
            double pulse = 0.65 + 0.35 * Math.sin(tick * 0.12);
            text(g, p.getCurse() == Player.Curse.SLOW ? "CURSED: SLOW" : "CURSED: WEAK", 6, y2 + 10, 0.55, new Color(200, 110, 255, (int) (255 * pulse)));
        }
        // ---- how many monsters are left (not on boss levels, where the boss bar tells the story)
        Enemy boss = world.findBoss();
        int left = world.getEnemiesLeft();
        if (boss == null && left > 0 && !world.isPortalOpen())
            text(g, "ENEMIES " + left, 6, y2 + 11.5, 0.5, new Color(214, 150, 128, 220));

        drawSlots(g, p);
        world.getLiniment().draw(g, VIEW_W - 14, 4);
        drawBoss(g, world, boss);
        drawGuide(g, world, playing);
        drawTalkBubble(g, world, playing, tick);
        drawNotice(g);
        if (oldAA != null) g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
    }

    private void notify(String text, Color c) { notice = text; noticeColor = c; noticeTimer = 200; }

    /** A notice (the portal opened, a gift received ...) on a bronze-and-glass ribbon that slides down and fades. */
    private void drawNotice(Graphics2D g) {
        if (noticeTimer <= 0) return;
        noticeTimer--;
        double al = Math.min(1.0, Math.min(noticeTimer / 30.0, (200 - noticeTimer) / 20.0)), cx = VIEW_W / 2.0;
        double ps = 0.75, tw = MenuFont.width(notice, ps, 1.6), w = tw + 30, h = 11, x = cx - w / 2, y = (bossOn ? 46 : 31) - (1 - al) * 6;
        java.awt.Composite keep = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) Math.max(0.02, Math.min(1, al))));
        rect(g, new Color(0, 0, 0, 100), x + 0.6, y + 1, w, h);
        for (double k = 0; k < h; k += 0.5) rect(g, new Color(16, 10, 14, 226), x, y + k, w, 0.55);
        rect(g, new Color(8, 5, 6), x - 0.7, y - 0.7, w + 1.4, 0.7); rect(g, new Color(8, 5, 6), x - 0.7, y + h, w + 1.4, 0.7);
        rect(g, new Color(noticeColor.getRed(), noticeColor.getGreen(), noticeColor.getBlue(), 230), x, y, w, 0.6);
        rect(g, new Color(150, 106, 52), x, y + h - 0.6, w, 0.6);
        for (int side = 0; side < 2; side++) {
            double dx = side == 0 ? x + 5 : x + w - 5;
            java.awt.geom.Path2D.Double d = new java.awt.geom.Path2D.Double(); d.moveTo(dx, y + 3); d.lineTo(dx + 2.4, y + 5.5); d.lineTo(dx, y + 8); d.lineTo(dx - 2.4, y + 5.5); d.closePath();
            g.setColor(new Color(noticeColor.getRed(), noticeColor.getGreen(), noticeColor.getBlue(), 240)); g.fill(d);
        }
        g.setComposite(keep);
        MenuFont.draw(g, notice, cx - tw / 2 + 0.5, y + 2.9 + 0.5, ps, a(new Color(0, 0, 0, 200), al), 1.6);
        MenuFont.draw(g, notice, cx - tw / 2, y + 2.9, ps, a(noticeColor, al), 1.6);
    }

    // ---------------------------------------------------------------- item slots (weapons and skills at the bottom left, potions at the bottom right)
    private long hudTick;

    private void drawSlots(Graphics2D g, Player p) {
        final double size = 15, gap = 3, y = VIEW_H - size - 5;
        double x = 6;
        for (DamageType t : DamageType.values()) {
            Weapon w = p.getInventory().get(t);
            if (w == null) continue;
            slot(g, x, y, size);
            boolean empty = w.getAmmo() == 0;
            double al = empty ? 0.3 : 1.0;
            double cx = x + size / 2, cy = y + size / 2;
            glowBehind(g, cx, cy, size, t == DamageType.HOLY_WATER ? new Color(110, 180, 255) : t == DamageType.GARLIC ? new Color(240, 236, 190) : new Color(200, 220, 255), empty ? 0.2 : 0.8);
            if (t == DamageType.SWORD && p.hasPandaySword()) EspadaArt.draw(g, cx - 3.6, cy + 3.6, -Math.PI / 4, 11.5, 0.7, hudTick++);
            else if (t == DamageType.SWORD) swordIcon(g, cx, cy, al);
            else if (t == DamageType.HOLY_WATER) iconSprite(g, SpriteBank.holyWater(), cx, cy - 0.5, 10, al);
            else iconSprite(g, SpriteBank.garlic(), cx, cy - 0.5, 10, al);
            shade(g, x, y, size, w.getCooldownFraction());
            UiKit.keycap(g, x + 1.5, y + 1.5, t.getKey(), 0.5);                                              // the key that uses it (J, 1, 2)
            if (w.getAmmo() >= 0) UiKit.badge(g, x + size - 1.5, y + size - 1.5, String.valueOf(w.getAmmo()), empty);
            else if (t != DamageType.SWORD) UiKit.badge(g, x + size - 1.5, y + size - 1.5, "INF", false);        // unlimited supply (the last dwende's gift)
            x += size + gap;
        }
        x += 4;                                                                                      // a little gap between weapons and skills
        for (Skill s : p.getSkills()) {
            slot(g, x, y, size);
            boolean can = p.getMana() >= s.getManaCost();
            double cx = x + size / 2, cy = y + size / 2;
            glowBehind(g, cx, cy, size, s instanceof HolyBurst ? new Color(255, 230, 140) : new Color(90, 190, 255), can ? 0.9 : 0.15);
            if (s instanceof HolyBurst) burstIcon(g, cx, cy, can ? 1 : 0.3);
            else if (s instanceof PandaySlam) EspadaArt.draw(g, cx, cy - 3.4, Math.PI / 2, 9, can ? 0.8 : 0, 0);
            else iconSprite(g, SpriteBank.slashWave(), cx, cy, 11, can ? 1 : 0.3);
            shade(g, x, y, size, s.getCooldownFraction());
            UiKit.keycap(g, x + 1.5, y + 1.5, s.getKey(), 0.5);
            if (!can) rect(g, new Color(40, 70, 190, 70), x + 0.6, y + 0.6, size - 1.2, size - 1.2);       // blue tint: not enough mana yet
            x += size + gap;
        }
        double px = VIEW_W - 6 - size * 2 - gap;
        for (int k = 0; k < 2; k++) {
            int count = k == 0 ? p.getHpPotions() : p.getManaPotions();
            slot(g, px, y, size);
            glowBehind(g, px + size / 2, y + size / 2, size, k == 0 ? new Color(255, 90, 100) : new Color(100, 150, 255), count > 0 ? 0.7 : 0.1);
            iconSprite(g, k == 0 ? SpriteBank.hpPotion() : SpriteBank.manaPotion(), px + size / 2, y + size / 2 - 0.5, 10, count > 0 ? 1.0 : 0.3);
            String n = String.valueOf(count);
            UiKit.badge(g, px + size - 1.5, y + size - 1.5, n, count <= 0);
            UiKit.keycap(g, px + 1.5, y + 1.5, k == 0 ? "Z" : "X", 0.5);                                   // the key that drinks it
            px += size + gap;
        }
    }

    /** A soft coloured light behind an icon, so every item glows in its own colour inside the slot. */
    private static void glowBehind(Graphics2D g, double cx, double cy, double size, Color c, double strength) {
        g.setPaint(new java.awt.RadialGradientPaint((float) cx, (float) cy, (float) (size * 0.62), new float[] { 0f, 1f },
                new Color[] { new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (Math.max(0, Math.min(1, strength)) * 80)), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0) }));
        g.fill(new Ellipse2D.Double(cx - size * 0.62, cy - size * 0.62, size * 1.24, size * 1.24));
        g.setPaint(null);
    }

    /** The cooldown: a dark clock-wipe turns round the slot (like the best action games) and a bright hand marks where it is. */
    private static void shade(Graphics2D g, double x, double y, double size, double f) {
        if (f <= 0.01) return;
        java.awt.Shape old = g.getClip();
        g.clip(new Rectangle2D.Double(x + 0.7, y + 0.7, size - 1.4, size - 1.4));
        double cx = x + size / 2, cy = y + size / 2, r = size * 0.9;
        g.setColor(new Color(0, 0, 0, 170));
        g.fill(new java.awt.geom.Arc2D.Double(cx - r, cy - r, r * 2, r * 2, 90, -360 * f, java.awt.geom.Arc2D.PIE));
        double ang = Math.toRadians(90 - 360 * f);
        g.setColor(new Color(255, 236, 190, 190));
        g.setStroke(new java.awt.BasicStroke(0.6f));
        g.draw(new java.awt.geom.Line2D.Double(cx, cy, cx + Math.cos(ang) * r, cy - Math.sin(ang) * r));
        g.setStroke(new java.awt.BasicStroke(1f));
        g.setClip(old);
    }

    // ---------------------------------------------------------------- boss bar and status words
    private double bossGhost = -1, bossIn;
    private boolean bossOn;

    /** A small skull for the boss plate. */
    private static void skullIcon(Graphics2D g, double cx, double cy, double s) {
        rect(g, new Color(30, 6, 8), cx - 3.6 * s, cy - 3.4 * s, 7.2 * s, 6.8 * s);
        rect(g, new Color(238, 228, 202), cx - 2.8 * s, cy - 2.6 * s, 5.6 * s, 4.4 * s); rect(g, new Color(238, 228, 202), cx - 1.8 * s, cy + 1.2 * s, 3.6 * s, 1.8 * s);
        rect(g, new Color(214, 36, 36), cx - 2 * s, cy - 1.4 * s, 1.4 * s, 1.4 * s); rect(g, new Color(214, 36, 36), cx + 0.6 * s, cy - 1.4 * s, 1.4 * s, 1.4 * s);
        rect(g, new Color(30, 6, 8), cx - 0.4 * s, cy + 0.2 * s, 0.8 * s, 1 * s);
    }

    /**
     * The boss plate: a bronze-and-glass plate that slides down from the top with the boss's name between two skulls, a carved bar with a
     * blood-red liquid, a pale "ghost" chip that trails behind each hit before it drains away, and (for the Kapre) a diamond at half health
     * where he vanishes and calls his horde. The bar throbs when the boss is nearly dead.
     */
    private void drawBoss(Graphics2D g, World world, Enemy boss) {
        bossOn = boss != null;
        if (boss == null) { bossShown = -1; bossGhost = -1; bossIn = 0; return; }
        double frac = boss.getHealth() / (double) boss.getMaxHealth();
        bossShown = ease(bossShown, frac, 0.2);
        bossGhost = bossGhost < 0 ? frac : (bossGhost > bossShown ? Math.max(bossShown, bossGhost - 0.004) : bossShown);       // the ghost waits, then drains slowly
        bossIn = Math.min(1, bossIn + 0.05);
        double slide = (1 - bossIn * bossIn * (3 - 2 * bossIn)) * -26, cx = VIEW_W / 2.0 + 36, pw = 152, px = cx - pw / 2, py = 3 + slide, ph = 24;
        String name = boss.getName().toUpperCase();
        // plate (smoked glass, bronze lip, studs)
        rect(g, new Color(0, 0, 0, 100), px + 0.6, py + 1.2, pw, ph);
        for (double k = 0; k < ph; k += 0.5) rect(g, new Color(14 + (int) (10 * k / ph), 8, 12, 214), px, py + k, pw, 0.55);
        rect(g, new Color(8, 5, 6), px - 0.7, py - 0.7, pw + 1.4, 0.7); rect(g, new Color(8, 5, 6), px - 0.7, py + ph, pw + 1.4, 0.7); rect(g, new Color(8, 5, 6), px - 0.7, py, 0.7, ph); rect(g, new Color(8, 5, 6), px + pw, py, 0.7, ph);
        rect(g, new Color(255, 232, 160, 200), px, py, pw, 0.5); rect(g, new Color(150, 106, 52), px, py + ph - 0.5, pw, 0.5);
        rect(g, new Color(176, 130, 66, 150), px, py, 0.5, ph); rect(g, new Color(176, 130, 66, 150), px + pw - 0.5, py, 0.5, ph);
        for (double[] c : new double[][] { { px, py }, { px + pw, py }, { px, py + ph }, { px + pw, py + ph } }) {
            java.awt.geom.Path2D.Double d = new java.awt.geom.Path2D.Double(); d.moveTo(c[0], c[1] - 1.5); d.lineTo(c[0] + 1.5, c[1]); d.lineTo(c[0], c[1] + 1.5); d.lineTo(c[0] - 1.5, c[1]); d.closePath();
            g.setColor(new Color(255, 214, 120)); g.fill(d);
        }
        // name between two skulls
        double nps = 0.78, nw = MenuFont.width(name, nps, 2.0);
        skullIcon(g, cx - nw / 2 - 8, py + 6.6, 0.9); skullIcon(g, cx + nw / 2 + 7, py + 6.6, 0.9);
        MenuFont.draw(g, name, cx - nw / 2 + 0.5, py + 4.3, nps, new Color(0, 0, 0, 200), 2.0);
        MenuFont.draw(g, name, cx - nw / 2, py + 3.8, nps, new Color(255, 186, 150), 2.0);
        // the bar
        double bx = px + 8, by = py + 13.6, bw = pw - 16, bh = 5.4;
        rect(g, new Color(0, 0, 0, 200), bx - 1.2, by - 1.2, bw + 2.4, bh + 2.4);
        rect(g, new Color(150, 106, 52), bx - 0.9, by - 0.9, bw + 1.8, 0.45); rect(g, new Color(110, 78, 40), bx - 0.9, by + bh + 0.45, bw + 1.8, 0.45);
        for (double k = 0; k < bh; k += 0.5) rect(g, new Color(46 - (int) (24 * k / bh), 8, 12), bx, by + k, bw, 0.55);
        double gw = bw * Math.max(0, Math.min(1, bossGhost)), fw = bw * Math.max(0, Math.min(1, bossShown));
        rect(g, new Color(255, 236, 214, 200), bx, by, gw, bh);                                                         // the pale chip of the last hit
        double throb = frac < 0.25 ? 0.5 + 0.5 * Math.sin(hudTick * 0.3) : 0;
        for (double k = 0; k < bh; k += 0.5) {
            double t = k / bh;
            rect(g, new Color((int) (240 - 70 * t + 15 * throb), (int) (80 - 54 * t), (int) (70 - 44 * t)), bx, by + k, fw, 0.55);
        }
        rect(g, new Color(255, 255, 255, 90), bx, by + 0.3, fw, 0.8);
        rect(g, new Color(255, 255, 255, 190), Math.max(bx, bx + fw - 0.7), by, 0.7, bh);
        for (int i = 1; i < 10; i++) rect(g, new Color(0, 0, 0, 90), bx + bw * i / 10.0 - 0.15, by, 0.3, bh);
        if (boss instanceof Kapre) {                                                                                     // the half-health mark: he will vanish and call his horde
            double mx = bx + bw * 0.5;
            java.awt.geom.Path2D.Double d = new java.awt.geom.Path2D.Double(); d.moveTo(mx, by - 2.6); d.lineTo(mx + 1.8, by - 0.8); d.lineTo(mx, by + 1); d.lineTo(mx - 1.8, by - 0.8); d.closePath();
            g.setColor(frac > 0.5 ? new Color(255, 214, 120) : new Color(120, 90, 60)); g.fill(d);
            rect(g, new Color(255, 214, 120, frac > 0.5 ? 220 : 80), mx - 0.2, by, 0.4, bh);
        }
        hudTick++;
        // what the boss is doing to you, as small tags under the plate
        double ty = py + ph + 3;
        if (boss instanceof Kapre) {
            Kapre kp = (Kapre) boss;
            if (kp.isHordePhase()) tag(g, "HE HIDES  -  DEFEAT HIS HORDE  " + kp.getMinionsLeft(), cx, ty, new Color(255, 190, 130));
            else if (world.getSmokeFrames() > 0) tag(g, "THE SMOKE BLINDS YOU", cx, ty, new Color(206, 210, 220));
        }
        int cursed = world.getPlayer().getReversedFrames();
        if (cursed > 0) {
            tag(g, "BALIKTAD  -  REVERSED", cx, ty, new Color(214, 140, 255));
            bar(g, cx - 30, ty + 10, 60, 1.4, cursed / (double) TikbalangBoss.CURSE_FRAMES, new Color(40, 10, 60), new Color(170, 90, 240), new Color(220, 160, 255));
        }
    }

    /** A small dark tag with centred text (status of the fight). */
    private static void tag(Graphics2D g, String text, double cx, double y, Color c) {
        double w = MenuFont.width(text, 0.55, 1.4) + 10;
        rect(g, new Color(8, 5, 8, 190), cx - w / 2, y, w, 7.4);
        rect(g, new Color(c.getRed(), c.getGreen(), c.getBlue(), 160), cx - w / 2, y + 7.4, w, 0.5);
        MenuFont.draw(g, text, cx - w / 2 + 5, y + 1.8, 0.55, c, 1.4);
    }

    // ---------------------------------------------------------------- the tutorial's single small tip
    private static final java.util.Set<String> KEYS = new java.util.HashSet<>(java.util.Arrays.asList("A", "D", "W", "J", "U", "E", "M", "Z", "X", "1", "2", "3", "4", "SPACE", "SHIFT", "ESC", "ENTER"));

    /**
     * The tutorial tip: a bronze-and-glass card that slides in under the status bars. Keys named in the tip (A, D, SPACE, J ...) are drawn as little
     * bronze key caps inside the sentence, a tab shows which tip this is, and the card turns green with a check when the step is done.
     */
    private void drawGuide(Graphics2D g, World world, boolean playing) {
        TutorialGuide guide = world.getGuide();
        if (guide == null || !playing || guide.getAlpha() <= 0.01) return;
        double al = guide.getAlpha();
        boolean done = guide.isDone();
        double ps = 0.62, maxW = 262;
        String[] words = guide.getText().split(" ");
        // lay the words out in lines (a key cap is a little wider than its letter)
        java.util.List<java.util.List<String>> lines = new java.util.ArrayList<>();
        java.util.List<String> cur = new java.util.ArrayList<>();
        double curW = 0, widest = 0;
        for (String wd : words) {
            double ww = tipWidth(wd, ps) + 3.2;
            if (!cur.isEmpty() && curW + ww > maxW) { lines.add(cur); widest = Math.max(widest, curW); cur = new java.util.ArrayList<>(); curW = 0; }
            cur.add(wd); curW += ww;
        }
        if (!cur.isEmpty()) { lines.add(cur); widest = Math.max(widest, curW); }
        double pw = widest + 30, ph = 8 + lines.size() * 9.5, px = (VIEW_W - pw) / 2.0, py = 41 - (1 - al) * 6;
        java.awt.Composite keep = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) Math.max(0.02, Math.min(1, al))));
        Plates.glass(g, px, py, pw, ph, 218);
        if (done) { rect(g, new Color(110, 230, 140, 230), px, py, pw, 0.7); rect(g, new Color(110, 230, 140, 40), px + 1, py + 1, pw - 2, ph - 2); }
        String tag = guide.getProgress().replace("/", " OF ");
        Plates.tab(g, px + 12, py, tag);
        double sx = px + 9;                                                                                         // the marker on the left: a gold diamond, or a green check when done
        if (done) { rect(g, new Color(110, 230, 140), sx - 1.2, py + ph / 2 + 0.2, 1.4, 1.4); rect(g, new Color(110, 230, 140), sx - 0.2, py + ph / 2 + 1.2, 1.4, 1.4); rect(g, new Color(110, 230, 140), sx + 1.0, py + ph / 2 - 0.4, 1.4, 1.4); rect(g, new Color(110, 230, 140), sx + 2.2, py + ph / 2 - 1.6, 1.4, 1.4); }
        else Plates.diamond(g, sx + 1, py + ph / 2 + 0.6, 2.2, new Color(255, 214, 120, 230));
        double ty = py + 5;
        for (java.util.List<String> line : lines) {
            double lx = px + 17;
            for (String wd : line) lx = tipWord(g, wd, lx, ty, ps, done) + 3.2;
            ty += 9.5;
        }
        g.setComposite(keep);
    }

    private static String stripEnd(String w) { return w.replaceAll("[.,;:!?)]+$", ""); }

    private static double tipWidth(String w, double ps) {
        String core = stripEnd(w);
        if (KEYS.contains(core)) return MenuFont.width(core, 0.55, 1.0) + 4.4 + MenuFont.width(w.substring(core.length()), ps, 1.3);
        return MenuFont.width(w, ps, 1.3);
    }

    /** One word of a tip; a key name becomes a bronze key cap. Returns the x after it. */
    private static double tipWord(Graphics2D g, String w, double x, double y, double ps, boolean done) {
        String core = stripEnd(w);
        Color txt = done ? new Color(170, 244, 186) : new Color(240, 238, 246);
        if (KEYS.contains(core)) {
            double kw = MenuFont.width(core, 0.55, 1.0) + 4.4;
            rect(g, new Color(0, 0, 0, 160), x - 0.5, y - 1.4, kw + 1, 8.2);
            rect(g, new Color(176, 130, 66), x, y - 0.9, kw, 7.2); rect(g, new Color(255, 232, 160), x, y - 0.9, kw, 0.6); rect(g, new Color(60, 42, 34), x + 0.6, y - 0.3, kw - 1.2, 5.0);
            MenuFont.draw(g, core, x + 2.2, y + 0.3, 0.55, new Color(255, 214, 120), 1.0);
            String rest = w.substring(core.length());
            if (!rest.isEmpty()) MenuFont.draw(g, rest, x + kw, y, ps, txt, 1.3);
            return x + kw + MenuFont.width(rest, ps, 1.3);
        }
        MenuFont.draw(g, w, x + 0.5, y + 0.5, ps, new Color(0, 0, 0, 190), 1.3);
        MenuFont.draw(g, w, x, y, ps, txt, 1.3);
        return x + MenuFont.width(w, ps, 1.3);
    }

    // ---------------------------------------------------------------- a small key bubble over the dwende when Bokbok is next to him
    private void drawTalkBubble(Graphics2D g, World world, boolean playing, long tick) {
        if (!playing || !world.isNearDwende()) return;
        double sx = world.getDwende().getX() - world.getCameraX() + world.getDwende().getWidth() / 2.0, sy = world.getDwende().getY() - 24 + Math.sin(tick * 0.08) * 1.2;
        UiKit.frame(g, sx - 5, sy - 5, 10, 10, false);
        MenuFont.draw(g, "E", sx - MenuFont.width("E", 0.7, 0) / 2, sy - 2.4, 0.7, new Color(255, 226, 150), 0);
        Path2D.Double tail = new Path2D.Double();
        tail.moveTo(sx - 2, sy + 5); tail.lineTo(sx + 2, sy + 5); tail.lineTo(sx, sy + 8); tail.closePath();
        g.setColor(new Color(24, 14, 12));
        g.fill(tail);
    }
}

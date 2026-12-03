package sugilanon.story;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.art.*;
import sugilanon.menu.MenuFont;
import sugilanon.intro.IntroAudio;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * THE GIFT OF THE ESPADA: the world goes dark, a pillar of light opens, the sword descends, bursts into blue fire and its name
 * appears. A small timeline driven by one frame counter. Same two calls as StoryScene: update() and draw().
 */
public final class SwordReveal {
    private static final int W = World.VIEW_W, H = World.VIEW_H;
    private static final int IMPACT = 112, SKIPPABLE = 175, CLOSE = 24;
    private static final double CX = W / 2.0, CY = 80;

    private final IntroAudio audio;
    private int t, closing;

    public SwordReveal() { this(true); }

    /** @param withAudio false for tests without a sound card */
    public SwordReveal(boolean withAudio) {
        audio = new IntroAudio(withAudio);
        audio.play(IntroAudio.Sfx.DEEP);
        audio.play(IntroAudio.Sfx.CHIME);
    }

    /** One game frame. Returns true when the scene is over. */
    public boolean update(Input in) {
        t++;
        boolean ok = in.consume(KeyEvent.VK_ENTER) | in.consume(KeyEvent.VK_SPACE) | in.consume(KeyEvent.VK_E);
        in.clearPressed();
        if (t == IMPACT) { audio.play(IntroAudio.Sfx.IMPACT); GameAudio.play(Cue.LEVEL_UP); }
        if (t == IMPACT + 30) audio.play(IntroAudio.Sfx.CHIME);
        if (closing > 0) closing++;
        else if (ok && t > SKIPPABLE) { closing = 1; audio.fadeOutAndClose(0.8); }
        return closing > CLOSE;
    }

    private static double ease(double v) { v = Math.max(0, Math.min(1, v)); return v * v * (3 - 2 * v); }
    private static Color a(int r, int g, int b, double al) { return new Color(r, g, b, (int) (255 * Math.max(0, Math.min(1, al)))); }

    public void draw(Graphics2D g0, long tick) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double out = closing > 0 ? 1 - ease(closing / (double) CLOSE) : 1;
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) out));
        double dark = ease(t / 40.0);
        g.setColor(a(3, 6, 22, 0.92 * dark));
        g.fill(new Rectangle2D.Double(0, 0, W, H));
        double shake = t >= IMPACT ? Math.max(0, 1 - (t - IMPACT) / 30.0) * 3 : 0;
        g.translate(Math.sin(t * 2.3) * shake, Math.cos(t * 1.9) * shake);

        // rotating rays of light
        double rays = ease((t - 40) / 60.0) * (t >= IMPACT ? 1 : 0.5);
        for (int i = 0; i < 18; i++) {
            double ang = i * Math.PI * 2 / 18 + t * (i % 2 == 0 ? 0.004 : -0.003);
            double spread = i % 2 == 0 ? 0.075 : 0.035;
            Path2D ray = new Path2D.Double();
            ray.moveTo(CX, CY);
            ray.lineTo(CX + Math.cos(ang - spread) * 230, CY + Math.sin(ang - spread) * 230);
            ray.lineTo(CX + Math.cos(ang + spread) * 230, CY + Math.sin(ang + spread) * 230);
            ray.closePath();
            g.setColor(i % 3 == 0 ? a(255, 214, 120, 0.12 * rays) : a(80, 170, 255, 0.17 * rays));
            g.fill(ray);
        }
        // pillar from the sky
        double pillar = ease((t - 18) / 30.0) * (t < IMPACT ? 1 : 0.55);
        double pw = 26 + 4 * Math.sin(t * 0.2);
        g.setPaint(new GradientPaint((float) (CX - pw), 0, a(90, 180, 255, 0), (float) CX, 0, a(190, 230, 255, 0.55 * pillar), true));
        g.fill(new Rectangle2D.Double(CX - pw, -10, pw * 2, CY + 62));
        // halo
        double halo = ease((t - 30) / 60.0);
        float radius = (float) (66 + 5 * Math.sin(t * 0.09) + (t >= IMPACT ? 18 * Math.exp(-(t - IMPACT) / 20.0) : 0));
        g.setPaint(new RadialGradientPaint((float) CX, (float) CY, radius, new float[] { 0f, 1f }, new Color[] { a(120, 200, 255, 0.75 * halo), a(40, 110, 255, 0) }));
        g.fill(new Ellipse2D.Double(CX - radius, CY - radius, radius * 2, radius * 2));
        g.setPaint(null);

        // sparks circling the blade (behind half first)
        sparks(g, false);
        double fall = ease((t - 30) / (double) (IMPACT - 30));
        double bob = t >= IMPACT ? Math.sin((t - IMPACT) * 0.05) * 2.2 : 0;
        double gripY = -30 + (110 + 30) * fall + bob;
        Composite keep = g.getComposite();
        EspadaArt.draw(g, CX, gripY, -Math.PI / 2, 76, t < IMPACT ? 0.6 * fall : 1.0, tick);
        g.setComposite(keep);
        sparks(g, true);

        if (t >= IMPACT) {
            double k = t - IMPACT;
            for (int i = 0; i < 3; i++) {                                       // shock rings
                double r = (k - i * 7) * 4.6;
                if (r <= 0 || r > 190) continue;
                g.setStroke(new BasicStroke((float) Math.max(0.5, 3.5 - r / 60)));
                g.setColor(a(170, 220, 255, 1 - r / 190));
                g.draw(new Ellipse2D.Double(CX - r, CY - r * 0.55, r * 2, r * 1.1));
            }
            g.setStroke(new BasicStroke(1f));
        }
        // rising motes
        for (int i = 0; i < 34; i++) {
            double y = H - ((t * (0.35 + (i % 5) * 0.14) + i * 41) % (H + 20));
            double x = (i * 97 % W) + Math.sin(t * 0.03 + i) * 6;
            g.setColor(i % 4 == 0 ? a(255, 226, 140, 0.8 * dark) : a(150, 215, 255, 0.8 * dark));
            g.fill(new Rectangle2D.Double(x, y, i % 7 == 0 ? 1.6 : 0.9, i % 7 == 0 ? 1.6 : 0.9));
        }
        witnesses(g, ease((t - IMPACT) / 30.0) * out, tick);
        words(g, tick, out);
        if (t >= IMPACT) {
            double flash = Math.exp(-(t - IMPACT) / 7.0);
            g.setColor(a(230, 245, 255, flash));
            g.fill(new Rectangle2D.Double(-10, -10, W + 20, H + 20));
        }
        g.dispose();
    }

    private void sparks(Graphics2D g, boolean front) {
        double show = ease((t - 70) / 40.0);
        for (int i = 0; i < 12; i++) {
            double ang = t * 0.05 + i * Math.PI * 2 / 12;
            if ((Math.sin(ang) > 0) != front) continue;
            double x = CX + Math.cos(ang) * (26 + (i % 3) * 6), y = 40 + (i * 7 % 84) + Math.sin(ang) * 6;
            g.setColor(a(80, 170, 255, 0.35 * show));
            g.fill(new Ellipse2D.Double(x - 3, y - 3, 6, 6));
            g.setColor(a(235, 250, 255, show));
            g.fill(new Ellipse2D.Double(x - 1, y - 1, 2, 2));
        }
    }

    /** The hero and the dwende watch from both sides. */
    private void witnesses(Graphics2D g, double show, long tick) {
        if (show <= 0.01) return;
        Composite keep = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, show)));
        HeroSheet sheet = SpriteBank.heroSheet(GameSettings.getGender());
        if (sheet != null && sheet.getSprite() != null)
            sheet.getSprite().draw(g, 52 - 24, 128 - sheet.getFeetRow() * 3 / 4.0, sheet.getIdle() + (int) (tick / 9) % 4, true, false, 3);
        CreatureSheet dw = CreatureSheet.get("Duwende");
        if (dw != null) {
            CreatureSheet.Clip c = dw.clip("happy");
            dw.getSprite().draw(g, 268 - 20, 128 - dw.getFeetRow() * 2.5 / 4.0, c.start + (int) (tick / 9) % c.count, false, false, 2.5);
        }
        g.setComposite(keep);
    }

    private void words(Graphics2D g, long tick, double out) {
        double a1 = ease((t - IMPACT - 8) / 22.0) * out;
        if (a1 > 0) {
            String name = "ESPADA NI PANDAY";
            int letters = Math.min(name.length(), (t - IMPACT - 8) / 2 + 1);
            double ps = 2.4, x = CX - MenuFont.width(name, ps, 1.4) / 2;
            MenuFont.draw(g, name.substring(0, Math.max(0, letters)), x + 1.2, 11.2, ps, a(10, 40, 120, a1), 1.4);
            MenuFont.draw(g, name.substring(0, Math.max(0, letters)), x, 10, ps, a(255, 232, 150, a1), 1.4);
        }
        double a2 = ease((t - IMPACT - 36) / 24.0) * out;
        if (a2 > 0) {
            g.setColor(a(4, 10, 30, 0.82 * a2));
            g.fill(new Rectangle2D.Double(0, 134, W, 30));
            g.setColor(a(110, 190, 255, 0.9 * a2));
            g.fill(new Rectangle2D.Double(30, 134, W - 60, 0.7));
            g.fill(new Rectangle2D.Double(30, 163.3, W - 60, 0.7));
            MenuFont.drawCentered(g, "HOLY BLADE - DAMAGE 6", CX, 139, 1.2, a(190, 225, 255, a2), a(0, 0, 0, a2), 1.2);
            MenuFont.drawCentered(g, "NEW SKILL: BLADE SLAM - PRESS 4", CX, 152, 1.1, a(255, 214, 110, a2), a(0, 0, 0, a2), 1.2);
        }
        if (t > SKIPPABLE) {
            double blink = 0.5 + 0.5 * Math.sin(tick * 0.1);
            MenuFont.drawCentered(g, "PRESS ENTER", CX, 170, 0.8, a(235, 235, 245, (0.35 + 0.65 * blink) * out), a(0, 0, 0, out), 1);
        }
    }
}

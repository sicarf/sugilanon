package sugilanon.world;

import sugilanon.art.*;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * All the visual effects: sparks, dust, rings, glows, sword arcs and floating texts.
 * Everything here is only decoration, so it can never change how the game plays.
 */
public class Particles {
    private static final int MAX_SPARKS = 900;
    private static final Font TEXT_FONT = new Font(Font.MONOSPACED, Font.BOLD, 8);

    private static final class Spark {
        double x, y, vx, vy, size, gravity, drag = 0.96;
        int life, max;
        Color color;
        boolean shrink;
    }

    private static final class FloatText { double x, y; int life, max; String text; Color color; }
    private static final class Ring { double x, y, maxR; int life, max; Color color; double width; }
    private static final class Glow { double x, y, radius; int life, max; Color color; }
    private static final class Fx { CreatureSheet.Clip clip; double x, y, scale; int tick; boolean flip; }
    private static final class Puff { double x, y, vx, vy, r, grow; int life, max; int gray; }
    private static final class Arc { double x, y, reach; int life, max, dir, wait; Color color; }

    private final List<Spark> sparks = new ArrayList<>();
    private final List<FloatText> texts = new ArrayList<>();
    private final List<Ring> rings = new ArrayList<>();
    private final List<Glow> glows = new ArrayList<>();
    private final List<Arc> arcs = new ArrayList<>();
    private final List<Puff> puffs = new ArrayList<>();
    private final List<Fx> fxs = new ArrayList<>();
    private final Random rng = new Random();

    public void clear() { sparks.clear(); texts.clear(); rings.clear(); glows.clear(); arcs.clear(); puffs.clear(); fxs.clear(); }

    // ------------------------------------------------------------ creating effects
    /** A burst of glowing sparks flying out in every direction. */
    public void burst(double x, double y, Color c, int count, double speed) {
        for (int i = 0; i < count && sparks.size() < MAX_SPARKS; i++) {
            Spark s = new Spark();
            double a = rng.nextDouble() * Math.PI * 2, v = (0.3 + rng.nextDouble()) * speed;
            s.x = x; s.y = y; s.vx = Math.cos(a) * v; s.vy = Math.sin(a) * v;
            s.life = s.max = 16 + rng.nextInt(22);
            s.size = 0.6 + rng.nextDouble() * 0.9;
            s.color = c; s.gravity = speed > 1.0 ? 0.06 : 0; s.shrink = true;
            sparks.add(s);
        }
    }

    /** Sparks that fly mostly to one side (hit sparks, blood). dir = +1 right, -1 left. */
    public void spray(double x, double y, int dir, Color c, int count, double speed) {
        for (int i = 0; i < count && sparks.size() < MAX_SPARKS; i++) {
            Spark s = new Spark();
            double a = (rng.nextDouble() - 0.5) * 1.6, v = (0.5 + rng.nextDouble()) * speed;
            s.x = x; s.y = y; s.vx = Math.cos(a) * v * dir; s.vy = Math.sin(a) * v - 0.3;
            s.life = s.max = 14 + rng.nextInt(16);
            s.size = 0.5 + rng.nextDouble() * 1.1;
            s.color = c; s.gravity = 0.08; s.shrink = true;
            sparks.add(s);
        }
    }

    /** Puffs of dust that rise and fade (footsteps, landings, jumps). */
    public void dust(double x, double y, int dir, int count) {
        for (int i = 0; i < count && sparks.size() < MAX_SPARKS; i++) {
            Spark s = new Spark();
            s.x = x + (rng.nextDouble() - 0.5) * 3; s.y = y;
            s.vx = dir * (0.1 + rng.nextDouble() * 0.5) + (rng.nextDouble() - 0.5) * 0.5;
            s.vy = -0.1 - rng.nextDouble() * 0.35;
            s.life = s.max = 18 + rng.nextInt(14);
            s.size = 1.2 + rng.nextDouble() * 1.4;
            int g = 150 + rng.nextInt(40);
            s.color = new Color(g, g - 18, g - 40);
            s.gravity = -0.004; s.drag = 0.93; s.shrink = false;
            sparks.add(s);
        }
    }

    /** One tiny twinkle (used for trails behind magic). */
    public void sparkle(double x, double y, Color c) {
        if (sparks.size() >= MAX_SPARKS) return;
        Spark s = new Spark();
        s.x = x + (rng.nextDouble() - 0.5) * 2; s.y = y + (rng.nextDouble() - 0.5) * 2;
        s.vx = (rng.nextDouble() - 0.5) * 0.2; s.vy = -0.1 - rng.nextDouble() * 0.2;
        s.life = s.max = 12 + rng.nextInt(10); s.size = 0.5 + rng.nextDouble() * 0.6; s.color = c; s.shrink = true;
        sparks.add(s);
    }

    /** An expanding ring (shockwaves, level-up, big hits). */
    public void ring(double x, double y, Color c, double maxRadius, int life) {
        Ring r = new Ring();
        r.x = x; r.y = y; r.maxR = maxRadius; r.life = r.max = Math.max(4, life); r.color = c; r.width = 0.7;
        rings.add(r);
    }

    /** Billowing grey smoke (the Kapre\'s cigar and vanishing clouds). */
    public void smoke(double x, double y, int count, double spread) {
        for (int i = 0; i < count && puffs.size() < 260; i++) {
            Puff p = new Puff();
            p.x = x + (rng.nextDouble() - 0.5) * spread; p.y = y + (rng.nextDouble() - 0.5) * spread * 0.6;
            p.vx = (rng.nextDouble() - 0.5) * 0.7; p.vy = -0.15 - rng.nextDouble() * 0.5;
            p.r = 3 + rng.nextDouble() * 4; p.grow = 0.06 + rng.nextDouble() * 0.08;
            p.life = p.max = 40 + rng.nextInt(40); p.gray = 40 + rng.nextInt(50);
            puffs.add(p);
        }
    }

    /**
     * Plays one of the painted effect animations from the pack (hitBurst, dust, spiritSmoke, magic, fire, venomSplash, wind, slash, hit, swordArc)
     * centred on x,y. scale 1 = 16 game units wide.
     */
    public void fx(String name, double x, double y, double scale) { fx(name, x, y, scale, false); }

    public void fx(String name, double x, double y, double scale, boolean flip) {
        CreatureSheet fxSheet = CreatureSheet.get("Effects");
        if (fxSheet == null || fxs.size() > 80) return;
        CreatureSheet.Clip c = fxSheet.clip(name);
        if (c == null) return;
        Fx f = new Fx();
        f.clip = c; f.x = x; f.y = y; f.scale = scale; f.flip = flip;
        fxs.add(f);
    }

    /** A soft glowing flash of light. */
    public void glow(double x, double y, Color c, double radius, int life) {
        Glow gl = new Glow();
        gl.x = x; gl.y = y; gl.radius = radius; gl.life = gl.max = Math.max(3, life); gl.color = c;
        glows.add(gl);
    }

    /** A sweeping arc of light for sword slashes. */
    public void slash(double x, double y, boolean facingRight, double reach, Color c) { slash(x, y, facingRight, reach, c, 0); }

    /** @param delay game frames to wait before the arc appears (to match the wind-up of the swing) */
    public void slash(double x, double y, boolean facingRight, double reach, Color c, int delay) {
        Arc a = new Arc();
        a.wait = delay;
        a.x = x; a.y = y; a.reach = reach; a.dir = facingRight ? 1 : -1; a.life = a.max = 13; a.color = c;
        arcs.add(a);
    }

    public void text(double x, double y, String t, Color c) {
        FloatText f = new FloatText();
        f.x = x; f.y = y; f.text = t; f.color = c; f.life = f.max = 55;
        texts.add(f);
    }

    // ------------------------------------------------------------ updating
    public void update() {
        for (Iterator<Spark> it = sparks.iterator(); it.hasNext();) {
            Spark s = it.next();
            s.x += s.vx; s.y += s.vy;
            s.vy += s.gravity;
            s.vx *= s.drag;
            if (--s.life <= 0) it.remove();
        }
        for (Iterator<FloatText> it = texts.iterator(); it.hasNext();) {
            FloatText f = it.next();
            f.y -= 0.32;
            if (--f.life <= 0) it.remove();
        }
        for (Iterator<Puff> it = puffs.iterator(); it.hasNext();) {
            Puff p = it.next();
            p.x += p.vx; p.y += p.vy; p.r += p.grow;
            if (--p.life <= 0) it.remove();
        }
        for (Iterator<Fx> it = fxs.iterator(); it.hasNext();) {
            Fx f = it.next();
            if (++f.tick > Math.round(f.clip.getTotalMs() * 60f / 1000f)) it.remove();
        }
        for (Iterator<Ring> it = rings.iterator(); it.hasNext();) if (--it.next().life <= 0) it.remove();
        for (Iterator<Glow> it = glows.iterator(); it.hasNext();) if (--it.next().life <= 0) it.remove();
        for (Iterator<Arc> it = arcs.iterator(); it.hasNext();) {
            Arc a = it.next();
            if (a.wait > 0) a.wait--;
            else if (--a.life <= 0) it.remove();
        }
    }

    // ------------------------------------------------------------ drawing
    public void draw(Graphics2D g, int camX) {
        for (Glow gl : glows) {
            double p = gl.life / (double) gl.max;
            double r = gl.radius * (1.1 - 0.3 * p);
            g.setPaint(new RadialGradientPaint(new Point2D.Double(gl.x - camX, gl.y), (float) r, new float[] { 0f, 1f },
                    new Color[] { new Color(gl.color.getRed(), gl.color.getGreen(), gl.color.getBlue(), (int) (190 * p)),
                                  new Color(gl.color.getRed(), gl.color.getGreen(), gl.color.getBlue(), 0) }));
            g.fill(new Ellipse2D.Double(gl.x - camX - r, gl.y - r, r * 2, r * 2));
        }
        for (Puff p : puffs) {
            double f = p.life / (double) p.max;
            g.setColor(new Color(p.gray, p.gray - 4, p.gray + 2, (int) (150 * Math.min(1, f * 1.6))));
            g.fill(new Ellipse2D.Double(p.x - camX - p.r, p.y - p.r, p.r * 2, p.r * 1.7));
        }
        if (!fxs.isEmpty()) {
            CreatureSheet fxSheet = CreatureSheet.get("Effects");
            Object oldHint = g.getRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for (Fx f : fxs) {
                double half = 8 * f.scale;
                fxSheet.getSprite().draw(g, f.x - camX - half, f.y - half, f.clip.frameAt(f.tick), !f.flip, false, f.scale);
            }
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, oldHint != null ? oldHint : java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        }
        g.setPaint(Color.WHITE);
        for (Ring r : rings) {
            double p = 1 - r.life / (double) r.max, rad = r.maxR * Math.sin(p * Math.PI / 2);
            g.setStroke(new BasicStroke((float) (r.width * (1.2 - p))));
            g.setColor(new Color(r.color.getRed(), r.color.getGreen(), r.color.getBlue(), (int) (220 * (1 - p))));
            g.draw(new Ellipse2D.Double(r.x - camX - rad, r.y - rad * 0.55, rad * 2, rad * 1.1));
        }
        for (Arc a : arcs) {
            if (a.wait > 0) continue;
            double p = 1 - a.life / (double) a.max;
            double radius = a.reach * 0.85, extent = 150 * (1 - Math.pow(1 - Math.min(1, p * 2.0), 2));          // fast start, soft stop
            double cx = a.x - camX - a.dir * a.reach * 0.3;
            int alpha = (int) (235 * (1 - p));
            // right: sweeps clockwise from the upper right; left: mirrored
            double start = a.dir > 0 ? 75 : 105, sweep = a.dir > 0 ? -extent : extent;
            for (int k = 0; k < 3; k++) {
                g.setStroke(new BasicStroke((float) (2.6 - k * 0.8), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(k == 0 ? new Color(a.color.getRed(), a.color.getGreen(), a.color.getBlue(), alpha / 3)
                        : k == 1 ? new Color(a.color.getRed(), a.color.getGreen(), a.color.getBlue(), alpha * 2 / 3)
                        : new Color(255, 255, 255, alpha));
                g.draw(new Arc2D.Double(cx - radius, a.y - radius * 0.9, radius * 2, radius * 1.8, start, sweep, Arc2D.OPEN));
            }
        }
        g.setStroke(new BasicStroke(1f));
        for (Spark s : sparks) {
            double p = s.life / (double) s.max;
            double size = s.shrink ? s.size * (0.4 + 0.6 * p) : s.size * (1.6 - 0.6 * p);
            g.setColor(new Color(s.color.getRed(), s.color.getGreen(), s.color.getBlue(), (int) Math.max(0, Math.min(255, 255 * Math.min(1, p * 1.6)))));
            g.fill(new Rectangle2D.Double(s.x - camX - size / 2, s.y - size / 2, size, size));
        }
        for (FloatText f : texts) {
            double p = f.life / (double) f.max;
            double pop = p > 0.85 ? 1.0 + (p - 0.85) * 4 : 1.0;                      // pops in big, then settles
            int a = Math.max(0, Math.min(255, (int) (255 * Math.min(1, p * 2.2))));
            String t = f.text.toUpperCase();
            double ps = 0.85 * pop, w = sugilanon.menu.MenuFont.width(t, ps, 1.1), x = f.x - camX - w / 2, y = f.y - 3;
            Color dark = new Color(10, 4, 8, a);
            for (double[] o : new double[][] { { -0.8, 0 }, { 0.8, 0 }, { 0, -0.8 }, { 0, 0.8 }, { 0.8, 0.8 } }) sugilanon.menu.MenuFont.draw(g, t, x + o[0], y + o[1], ps, dark, 1.1);     // a dark outline so it reads on any picture
            sugilanon.menu.MenuFont.draw(g, t, x, y, ps, new Color(f.color.getRed(), f.color.getGreen(), f.color.getBlue(), a), 1.1);
        }

    }
}

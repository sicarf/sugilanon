package sugilanon.entity;

import sugilanon.world.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/**
 * OBSTACLE: one tile of spikes on the ground ('^' in a map). Touching them hurts Bokbok and bounces him up.
 * Jump over them, or dash through (dashing makes Bokbok untouchable). Their look changes with the area:
 * thorn brambles in the forest, glowing crystal shards in the cave, rusty iron spears in the graveyard.
 */
public class Spikes extends Entity {
    private final int theme;
    private int age;

    public Spikes(double x, double y, int theme) {
        super(x, y, 12, 9, 1);
        this.theme = theme;
    }

    @Override public int getDrawOrder() { return 6; }

    @Override
    public void update(World w) {
        age++;
        if (getBounds().intersects(w.getPlayer().getBounds())) w.hurtPlayer(1, getCenterX(), 1.6, -3.8);
    }

    @Override
    public void draw(Graphics2D g, int camX) {
        double x = getX() - 2 - camX, bottom = getY() + getHeight();
        switch (theme) {
            case 7: crystals(g, x, bottom); break;
            case 4: iron(g, x, bottom); break;
            default: brambles(g, x, bottom);
        }
    }

    private void brambles(Graphics2D g, double x, double bottom) {
        for (int k = 0; k < 4; k++) {                                                    // twisted stems with sharp red thorns
            double sx = x + 1.5 + k * 3.8, h = 6 + (k % 2) * 3;
            g.setColor(new Color(22, 40, 20));
            g.fill(new Rectangle2D.Double(sx - 0.6, bottom - h, 1.3, h));
            g.setColor(new Color(60, 96, 44));
            g.fill(new Rectangle2D.Double(sx - 0.6, bottom - h, 0.5, h));
            g.setColor(new Color(214, 60, 52));
            g.fill(new java.awt.geom.Path2D.Double() {{ moveTo(sx - 1.8, bottom - h * 0.4); lineTo(sx - 0.6, bottom - h * 0.55); lineTo(sx - 0.6, bottom - h * 0.25); closePath(); }});
            g.fill(new java.awt.geom.Path2D.Double() {{ moveTo(sx + 1.8, bottom - h * 0.7); lineTo(sx + 0.7, bottom - h * 0.85); lineTo(sx + 0.7, bottom - h * 0.55); closePath(); }});
            g.fill(new java.awt.geom.Path2D.Double() {{ moveTo(sx - 1.1, bottom - h - 2.4); lineTo(sx - 1.1 + 2.2, bottom - h - 2.4); lineTo(sx, bottom - h); closePath(); }});
        }
        g.setColor(new Color(20, 32, 16));
        g.fill(new Rectangle2D.Double(x, bottom - 1.4, 16, 1.4));
    }

    private void crystals(Graphics2D g, double x, double bottom) {
        Color[] cols = { new Color(110, 210, 255), new Color(190, 130, 255), new Color(110, 255, 210) };
        for (int k = 0; k < 3; k++) {
            double sx = x + 2.7 + k * 5, h = 7 + (k % 2) * 3.5;
            Color c = cols[Math.floorMod(k + (int) Math.floor(getX() / 16), 3)];     // (uses the world position: the screen position can be negative)
            double glow = 0.6 + 0.4 * Math.sin(age * 0.08 + k * 2 + x);
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (40 * glow)));
            g.fill(new java.awt.geom.Ellipse2D.Double(sx - 4, bottom - h - 2, 8, h + 4));
            g.setColor(c.darker().darker());
            g.fill(new java.awt.geom.Path2D.Double() {{ moveTo(sx - 2.4, bottom); lineTo(sx, bottom - h - 2); lineTo(sx + 2.4, bottom); closePath(); }});
            g.setColor(c);
            g.fill(new java.awt.geom.Path2D.Double() {{ moveTo(sx - 2.4, bottom); lineTo(sx, bottom - h - 2); lineTo(sx - 0.2, bottom); closePath(); }});
            g.setColor(new Color(255, 255, 255, 200));
            g.fill(new Rectangle2D.Double(sx - 0.3, bottom - h, 0.6, 2));
        }
    }

    private void iron(Graphics2D g, double x, double bottom) {
        for (int k = 0; k < 4; k++) {                                                    // rusty spear-tipped fence bars
            double sx = x + 1.6 + k * 4, h = 8 + (k % 2) * 2;
            g.setColor(new Color(34, 28, 28));
            g.fill(new Rectangle2D.Double(sx - 0.7, bottom - h, 1.4, h));
            g.setColor(new Color(120, 76, 54));
            g.fill(new Rectangle2D.Double(sx - 0.7, bottom - h, 0.5, h));
            g.setColor(new Color(190, 186, 190));
            g.fill(new java.awt.geom.Path2D.Double() {{ moveTo(sx - 1.6, bottom - h); lineTo(sx, bottom - h - 3.6); lineTo(sx + 1.6, bottom - h); closePath(); }});
            g.setColor(new Color(150, 20, 24, 200));                                     // old blood on the tips
            g.fill(new Rectangle2D.Double(sx - 0.3, bottom - h - 2, 0.7, 1.4));
        }
        g.setColor(new Color(40, 32, 32));
        g.fill(new Rectangle2D.Double(x, bottom - 3.4, 16, 1.2));
    }
}

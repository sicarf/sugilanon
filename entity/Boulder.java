package sugilanon.entity;

import sugilanon.audio.*;
import sugilanon.world.*;
import sugilanon.core.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/**
 * HAZARD: a boulder hurled by the Kapre. It flies in an arc, smashes on the floor or a wall (sending rock chips flying)
 * and hurts Bokbok if it hits him. Jump over it or dash through it.
 */
public class Boulder extends Entity {
    private final int damage;
    private double spin;
    private int age;

    public Boulder(double x, double y, double vx, double vy, int damage) {
        super(x, y, 14, 14, 1);
        this.vx = vx;
        this.vy = vy;
        this.damage = damage;
    }

    @Override public int getDrawOrder() { return 9; }

    @Override
    public void update(World w) {
        age++;
        vy += 0.13;
        setX(getX() + vx);
        setY(getY() + vy);
        spin += vx * 0.09;
        if (age % 3 == 0) w.getParticles().sparkle(getCenterX() - Math.signum(vx) * 5, getCenterY(), new Color(150, 140, 130));
        if (getBounds().intersects(w.getPlayer().getBounds()) && w.hurtPlayer(damage, getCenterX() - Math.signum(vx) * 4, 3.0, -3.2)) {
            w.getParticles().text(w.getPlayer().getCenterX(), w.getPlayer().getY() - 12, "BOULDER!", new Color(220, 200, 170));
            shatter(w);
            return;
        }
        if (w.getLevel().collides(getX() + 2, getY() + 2, getWidth() - 4, getHeight() - 4) || age > 240) shatter(w);
    }

    private void shatter(World w) {
        w.getParticles().burst(getCenterX(), getCenterY(), new Color(140, 132, 124), 26, 2.8);
        w.getParticles().burst(getCenterX(), getCenterY(), new Color(90, 84, 80), 14, 2.0);
        w.getParticles().ring(getCenterX(), getCenterY(), new Color(200, 190, 175), 30, 18);
        w.getParticles().dust(getCenterX(), getY() + getHeight(), 1, 5);
        w.getParticles().dust(getCenterX(), getY() + getHeight(), -1, 5);
        w.getParticles().smoke(getCenterX(), getCenterY(), 4, 12);
        w.getParticles().fx("dust", getCenterX(), getCenterY(), 1.8);
        w.shake(8);
        GameAudio.playAt(Cue.TIKBALANG_STOMP, getCenterX(), getCenterY(), 0.8);
        setHealth(0);
    }

    @Override
    public void draw(Graphics2D g, int camX) {
        AffineTransform old = g.getTransform();
        g.translate(getCenterX() - camX, getCenterY());
        g.rotate(spin);
        Path2D.Double rock = new Path2D.Double();
        double[][] pts = { { -7, -2 }, { -4, -6.5 }, { 2, -7 }, { 6.5, -3 }, { 7, 3 }, { 3, 7 }, { -3, 6.5 }, { -7, 3 } };
        rock.moveTo(pts[0][0], pts[0][1]);
        for (int i = 1; i < pts.length; i++) rock.lineTo(pts[i][0], pts[i][1]);
        rock.closePath();
        g.setColor(new Color(30, 26, 26));
        g.setStroke(new java.awt.BasicStroke(2.2f));
        g.draw(rock);
        g.setStroke(new java.awt.BasicStroke(1f));
        g.setColor(new Color(112, 106, 100));
        g.fill(rock);
        g.setColor(new Color(160, 152, 142));                                    // lit top
        g.fill(new java.awt.geom.Rectangle2D.Double(-4, -5.5, 6, 2));
        g.setColor(new Color(72, 66, 64));                                       // shadowed bottom
        g.fill(new java.awt.geom.Rectangle2D.Double(-3, 3, 8, 3));
        g.setColor(new Color(40, 36, 34));                                       // cracks
        g.drawLine(-2, -1, 1, 2);
        g.drawLine(1, 2, 3, 1);
        g.setTransform(old);
    }
}

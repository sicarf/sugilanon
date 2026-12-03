package sugilanon.entity;

import sugilanon.world.*;
import sugilanon.enemy.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/**
 * HAZARD: a rolling wave of soil thrown along the ground by the Tikbalang boss.
 * It rises out of the earth, runs across the floor and crumbles on walls. Jump over it (or stand on a ledge)!
 */
public class SoilWave extends Entity {
    private static final int RISE = 14, FADE = 16;
    private final int damage, maxLife;
    private final double dir;
    private int age;

    public SoilWave(double x, double y, double dir, double speed, int damage, int life) {
        super(x, y, 22, 13, 1);
        this.dir = dir;
        this.vx = dir * speed;
        this.damage = damage;
        this.maxLife = life;
        this.facingRight = dir > 0;
    }

    @Override public int getDrawOrder() { return 7; }

    @Override
    public void update(World w) {
        age++;
        setX(getX() + vx);
        double fx = dir > 0 ? getX() + getWidth() : getX();
        if (age > maxLife || w.getLevel().collides(fx + dir * 2, getY() + 2, 1, getHeight() - 4)) { crumble(w); return; }
        if (age % 3 == 0) {                                                       // flying dirt and dust behind the crest
            w.getParticles().dust(getCenterX() - dir * 6, getY() + getHeight(), (int) -dir, 1);
            w.getParticles().sparkle(getCenterX() + (age % 7 - 3), getY() + 2, new Color(176, 112, 70));
        }
        if (age > RISE / 2 && getBounds().intersects(w.getPlayer().getBounds())) {
            w.hurtPlayer(damage, getCenterX() - dir * 4, 2.4, -2.8);
        }
    }

    private void crumble(World w) {
        w.getParticles().burst(getCenterX(), getCenterY(), new Color(150, 90, 56), 14, 2.0);
        w.getParticles().dust(getCenterX(), getY() + getHeight(), 1, 4);
        w.getParticles().dust(getCenterX(), getY() + getHeight(), -1, 4);
        setHealth(0);
    }

    @Override
    public void draw(Graphics2D g, int camX) {
        double rise = Math.min(1.0, age / (double) RISE);
        double fade = age > maxLife - FADE ? Math.max(0, (maxLife - age) / (double) FADE) : 1.0;
        double bottom = getY() + getHeight(), left = getX() - camX;
        int cols = getWidth() / 2;
        for (int i = 0; i < cols; i++) {
            double front = dir > 0 ? i / (double) cols : 1 - i / (double) cols;       // tall at the front, low at the tail
            double wob = 0.55 + 0.45 * Math.abs(Math.sin(i * 1.7 + age * 0.45));
            double h = Math.max(1.5, getHeight() * rise * fade * (0.35 + 0.65 * front) * wob);
            double x = left + i * 2;
            g.setColor(new Color(96, 52, 34));
            g.fill(new Rectangle2D.Double(x, bottom - h, 2, h));
            g.setColor(new Color(160, 96, 60));
            g.fill(new Rectangle2D.Double(x, bottom - h + 1, 1.4, h - 1));
            g.setColor(new Color(236, 168, 100));
            g.fill(new Rectangle2D.Double(x, bottom - h, 2, 1.1));
            if (i % 3 == 0) {                                                          // glowing ember crack
                g.setColor(new Color(255, 130, 50, (int) (200 * fade)));
                g.fill(new Rectangle2D.Double(x + 0.5, bottom - h * 0.55, 0.7, Math.max(1, h * 0.3)));
            }
        }
    }
}

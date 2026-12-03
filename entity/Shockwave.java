package sugilanon.entity;

import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.enemy.*;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.BasicStroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/**
 * THE SHOCKWAVE of the Blade Slam. Two crests of blue light race away from the sword. When a crest reaches a monster:
 * weak monsters are destroyed; strong ones and bosses are badly hurt. A HashSet makes sure each is struck only once.
 */
public class Shockwave extends Projectile {
    private static final double REACH = 150, SPEED = 5, HEIGHT = 62;
    private static final int FADE = 16;
    private static final int LIFE = (int) (REACH / SPEED) + FADE;
    private static final Color BLUE = new Color(90, 180, 255);

    private final double originX, floorY;
    private final int bossDamage;
    private final Set<Enemy> struck = new HashSet<>();
    private int age;

    public Shockwave(double originX, double floorY, int powerBonus) {
        super(originX - 2, floorY - 6, 0, 0, 4, 4, DamageType.SWORD, 0, false, true, BLUE, LIFE);
        this.originX = originX;
        this.floorY = floorY;
        this.bossDamage = 8 + powerBonus;
    }

    private double front() { return Math.min(REACH, age * SPEED); }

    @Override
    public void update(World world) {
        if (++age > LIFE) { setHealth(0); return; }
        double r = front();
        if (age * SPEED <= REACH + SPEED) {
            world.getParticles().dust(originX + r, floorY, 1, 2);
            world.getParticles().dust(originX - r, floorY, -1, 2);
            for (Enemy e : new ArrayList<>(world.getEnemies())) {
                if (!e.isAlive() || Math.abs(e.getCenterX() - originX) > r + e.getWidth() / 2.0) continue;
                if (e.getY() > floorY + 20 || e.getY() + e.getHeight() < floorY - HEIGHT) continue;
                if (struck.add(e)) strike(world, e);
            }
        }
    }

    private void strike(World world, Enemy e) {
        int damage;
        if (e.isBoss()) damage = bossDamage;
        else if (e.isStrong()) damage = Math.max(1, (int) Math.round(e.getMaxHealth() * 0.35));
        else damage = e.getMaxHealth() * 3;                                 // weak creatures are simply wiped out
        e.hit(world, DamageType.SWORD, damage, originX);
        world.getParticles().burst(e.getCenterX(), e.getCenterY(), BLUE, 18, 2.2);
    }

    @Override
    public void draw(Graphics2D g, int camX) {
        double x = originX - camX, r = front();
        double fade = age * SPEED <= REACH ? 1 : Math.max(0, 1 - (age - REACH / SPEED) / FADE);
        Composite keep = g.getComposite();
        // pillar of light where the blade went in
        double pillar = Math.max(0, 1 - age / 20.0);
        if (pillar > 0) {
            double w = 6 + 22 * pillar;
            g.setPaint(new GradientPaint(0, (float) (floorY - 120), new Color(90, 180, 255, 0), 0, (float) floorY, new Color(150, 215, 255, (int) (220 * pillar))));
            g.fill(new Rectangle2D.Double(x - w / 2, floorY - 120, w, 120));
            g.setColor(new Color(255, 255, 255, (int) (230 * pillar)));
            g.fill(new Rectangle2D.Double(x - w / 8, floorY - 90, w / 4, 90));
        }
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) fade));
        // rings spreading over the ground
        g.setStroke(new BasicStroke(2.2f));
        g.setColor(new Color(130, 205, 255, 210));
        g.draw(new Ellipse2D.Double(x - r, floorY - r * 0.12, r * 2, r * 0.24));
        g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(240, 252, 255, 200));
        g.draw(new Ellipse2D.Double(x - r * 0.72, floorY - r * 0.09, r * 1.44, r * 0.18));
        // the two crests: jagged blades of light, tallest at the front
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 5; i++) {
                double d = r - i * 9;
                if (d <= 4) break;
                double h = (26 - i * 4.5) * (0.75 + 0.25 * Math.sin(age * 0.9 + i * 2));
                double bx = x + side * d;
                Path2D spike = new Path2D.Double();
                spike.moveTo(bx - side * 7, floorY);
                spike.lineTo(bx + side * 3, floorY - h);
                spike.lineTo(bx + side * 5, floorY);
                spike.closePath();
                g.setColor(new Color(70, 160, 255, 220 - i * 34));
                g.fill(spike);
                g.setColor(new Color(230, 248, 255, 220 - i * 40));
                g.fill(new Rectangle2D.Double(bx + side * 2 - 0.7, floorY - h * 0.7, 1.4, h * 0.7));
            }
        }
        g.setStroke(new BasicStroke(1f));
        g.setComposite(keep);
    }
}

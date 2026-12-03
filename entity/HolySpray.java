package sugilanon.entity;

import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.enemy.*;
import sugilanon.player.Player;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * HOLY WATER SHOWER (INHERITANCE + POLYMORPHISM: it is a Projectile, so the World updates and draws it like any other).
 * The hero shakes the bottle and a fan of droplets rains out in front for a moment. One shower is ONE attack:
 * a HashSet remembers who already got wet, so each enemy is hit once however many drops touch it.
 */
public class HolySpray extends Projectile {
    private static final int SHAKE_FRAMES = 18, DROPS_PER_FRAME = 4, DROP_LIFE = 34;
    private static final double GRAVITY = 0.12;
    private static final Color WATER = new Color(120, 200, 255), FOAM = new Color(232, 252, 255);

    private static final class Drop {
        double x, y, vx, vy;
        int life = DROP_LIFE;
    }

    private final Player owner;
    private final int dir, damage;
    private final List<Drop> drops = new ArrayList<>();
    private final Set<Enemy> wet = new HashSet<>();
    private final Random rng = new Random();
    private int age;

    public HolySpray(Player owner, int damage) {
        super(owner.getCenterX(), owner.getY(), 0, 0, 4, 4, DamageType.HOLY_WATER, damage, false, true, WATER, SHAKE_FRAMES + DROP_LIFE);
        this.owner = owner;
        this.dir = owner.isFacingRight() ? 1 : -1;
        this.damage = damage;
    }

    private double handX() { return owner.getCenterX() + dir * 5; }
    private double handY() { return owner.getY() + 4; }

    @Override
    public void update(World world) {
        if (age++ < SHAKE_FRAMES) emit();
        for (Iterator<Drop> it = drops.iterator(); it.hasNext();) {
            Drop d = it.next();
            d.vy += GRAVITY;
            d.x += d.vx;
            d.y += d.vy;
            if (--d.life <= 0 || world.getLevel().collides(d.x - 1, d.y - 1, 2, 2)) {
                if (rng.nextInt(3) == 0) world.getParticles().sparkle(d.x, d.y - 1, WATER);      // little splashes
                it.remove();
                continue;
            }
            soak(world, d);
        }
        if (age >= SHAKE_FRAMES && drops.isEmpty()) { setHealth(0); return; }
        follow();
    }

    /** New droplets leave the bottle in a fan from high above the head to a bit below the waist. */
    private void emit() {
        for (int i = 0; i < DROPS_PER_FRAME; i++) {
            double angle = Math.toRadians(-55 + 70 * rng.nextDouble());       // negative = upwards
            double speed = 1.5 + 1.8 * rng.nextDouble();
            Drop d = new Drop();
            d.x = handX();
            d.y = handY();
            d.vx = dir * Math.cos(angle) * speed;
            d.vy = Math.sin(angle) * speed;
            drops.add(d);
        }
    }

    private void soak(World world, Drop d) {
        for (Enemy e : world.getEnemies()) {
            if (e.isAlive() && e.getBounds().intersects(d.x - 2, d.y - 2, 4, 4) && wet.add(e)) {
                e.hit(world, DamageType.HOLY_WATER, damage, owner.getCenterX());
                world.getParticles().burst(d.x, d.y, WATER, 10, 1.5);
                world.getParticles().fx("venomSplash", e.getCenterX(), e.getCenterY() + 4, 1.0);      // the holy water splashes on the monster
            }
        }
    }

    /** Keeps the entity in the middle of the drops, so the light and glow follow the water. */
    private void follow() {
        double sx = handX(), sy = handY();
        if (!drops.isEmpty()) {
            sx = 0;
            sy = 0;
            for (Drop d : drops) { sx += d.x; sy += d.y; }
            sx /= drops.size();
            sy /= drops.size();
        }
        setX(sx - getWidth() / 2.0);
        setY(sy - getHeight() / 2.0);
    }

    @Override
    public void draw(Graphics2D g, int camX) {
        for (Drop d : drops) {
            int alpha = Math.min(255, 60 + d.life * 12);
            g.setColor(new Color(76, 152, 216, alpha / 2));                    // short tail
            g.fill(new Rectangle2D.Double(d.x - camX - d.vx * 1.2 - 0.5, d.y - d.vy * 1.2 - 0.5, 1, 1));
            g.setColor(new Color(WATER.getRed(), WATER.getGreen(), WATER.getBlue(), alpha));
            g.fill(new Rectangle2D.Double(d.x - camX - 0.9, d.y - 0.9, 1.8, 1.8));
            g.setColor(new Color(FOAM.getRed(), FOAM.getGreen(), FOAM.getBlue(), alpha));
            g.fill(new Rectangle2D.Double(d.x - camX - 0.4, d.y - 0.6, 0.8, 0.8));
        }
        if (age <= SHAKE_FRAMES) {                                             // the bottle, tipped forward and shaking
            Sprite bottle = SpriteBank.holyWater();
            Graphics2D b = (Graphics2D) g.create();
            b.translate(handX() - camX, handY());
            b.rotate(dir * Math.toRadians(75 + 20 * Math.sin(age * 1.4)));
            bottle.draw(b, -bottle.getWidthUnits() * 0.35, -bottle.getHeightUnits() * 0.35, 0, true, false, 0.7);
            b.dispose();
        }
    }
}

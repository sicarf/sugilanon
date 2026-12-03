package sugilanon.entity;

import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.enemy.*;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.HashSet;
import java.util.Set;

/**
 * A thrown bottle, garlic clove or slash wave. Dies on walls.
 * Piercing waves keep a HashSet of enemies already hit so nobody is hit twice.
 */
public class Projectile extends Entity {
    private final DamageType type;
    private final int damage;
    private final boolean gravity, pierce;
    private final Color color;
    private final Set<Enemy> alreadyHit = new HashSet<>();
    private int life;

    public Projectile(double x, double y, double vx, double vy, int w, int h, DamageType type,
                      int damage, boolean gravity, boolean pierce, Color color, int life) {
        super(x, y, w, h, 1);
        this.vx = vx;
        this.vy = vy;
        this.type = type;
        this.damage = damage;
        this.gravity = gravity;
        this.pierce = pierce;
        this.color = color;
        this.life = life;
    }

    @Override public int getDrawOrder() { return 9; }

    public Color getGlowColor() { return color; }

    @Override
    public void update(World world) {
        if (--life <= 0) { splash(world); return; }
        if (gravity) vy += 0.12;
        setX(getX() + vx);
        setY(getY() + vy);
        if (pierce) world.getParticles().sparkle(getCenterX() - Math.signum(vx) * 3, getCenterY() + (life % 5 - 2) * 2, color);
        else if (life % 2 == 0) world.getParticles().sparkle(getCenterX(), getCenterY(), color);
        if (world.getLevel().collides(getX(), getY(), getWidth(), getHeight())) { splash(world); return; }
        for (Enemy e : world.getEnemies()) {
            if (e.isAlive() && getBounds().intersects(e.getBounds()) && alreadyHit.add(e)) {
                e.hit(world, type, damage, getCenterX() - Math.signum(vx) * 6);
                if (!pierce) { splash(world); return; }
            }
        }
    }

    private void splash(World world) {
        world.getParticles().burst(getCenterX(), getCenterY(), color, pierce ? 4 : 8, 1.4);
        setHealth(0);
    }

    private Sprite sprite() {
        if (pierce) return SpriteBank.slashWave();
        switch (type) {
            case GARLIC:     return SpriteBank.garlic();
            default:         return null;          // unknown kinds use the simple square below
        }
    }

    @Override
    public void draw(Graphics2D g, int camX) {
        Sprite s = sprite();
        if (s != null) {
            s.draw(g, getX() - camX + (getWidth() - s.getWidthUnits()) / 2.0, getY() + (getHeight() - s.getHeightUnits()) / 2.0,
                    0, vx >= 0, false);
            return;
        }
        int x = (int) getX() - camX, y = (int) getY();
        g.setColor(color);
        g.fillRect(x, y, getWidth(), getHeight());
        g.setColor(Color.WHITE);
        g.fillRect(x + 1, y + 1, 1, 1);
    }
}

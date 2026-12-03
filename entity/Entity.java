package sugilanon.entity;

import sugilanon.world.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * ABSTRACTION + ENCAPSULATION:
 * Base class of everything that lives in the world (Bokbok, enemies, dwende, projectiles).
 * Position, size and health are PRIVATE and only reachable through getters/setters.
 */
public abstract class Entity {
    private static final double GRAVITY = 0.25;
    private static final double MAX_FALL = 6.0;

    private double x, y;
    private final int width, height;
    private int health;
    private int maxHealth;

    // protected: subclasses (children) may use these directly (inheritance)
    protected double vx, vy;
    protected boolean onGround, hitWall;
    protected boolean facingRight = true;

    protected Entity(double x, double y, int width, int height, int health) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.health = health;
        this.maxHealth = health;
    }

    // ---- abstract: every child MUST define its own behaviour & looks (polymorphism) ----
    public abstract void update(World world);
    public abstract void draw(Graphics2D g, int camX);

    // ---- encapsulated access ----
    public double getX() { return x; }
    public double getY() { return y; }
    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public int getHealth() { return health; }
    public int getMaxHealth() { return maxHealth; }
    public double getVy() { return vy; }
    public boolean isOnGround() { return onGround; }
    public boolean isFacingRight() { return facingRight; }

    /** Health is always kept between 0 and maxHealth. */
    public void setHealth(int h) { this.health = Math.max(0, Math.min(h, maxHealth)); }

    public boolean isAlive() { return health > 0; }

    /** Used by level ups and agimat: raises the cap and heals by the same amount. */
    public void setMaxHealth(int m) { maxHealth = Math.max(1, m); health = Math.min(health, maxHealth); }

    public void increaseMaxHealth(int n) { maxHealth += n; health += n; }

    /** Lower number = drawn first (behind). Used to sort entities before drawing. */
    public int getDrawOrder() { return 5; }

    public void takeDamage(int amount) { setHealth(health - Math.max(0, amount)); }

    public double getCenterX() { return x + width / 2.0; }
    public double getCenterY() { return y + height / 2.0; }

    public Rectangle getBounds() { return new Rectangle((int) x, (int) y, width, height); }

    public double distanceTo(Entity other) {
        return Math.hypot(getCenterX() - other.getCenterX(), getCenterY() - other.getCenterY());
    }

    /** Gravity + tile collision with snapping (axis by axis). */
    protected void applyPhysics(Level level, boolean gravity) {
        final int T = Level.TILE;
        if (gravity) vy = Math.min(vy + GRAVITY, MAX_FALL);
        hitWall = false;

        x += vx;
        if (level.collides(x, y, width, height)) {
            if (vx > 0) x = Math.floor((x + width) / T) * T - width;
            else if (vx < 0) x = (Math.floor(x / T) + 1) * T;
            hitWall = true;
            vx = 0;
        }

        y += vy;
        onGround = false;
        if (level.collides(x, y, width, height)) {
            if (vy > 0) {
                y = Math.floor((y + height) / T) * T - height;
                onGround = true;
            } else if (vy < 0) {
                y = (Math.floor(y / T) + 1) * T;
            }
            vy = 0;
        }
    }

    /** Draws a pixel rectangle relative to this entity, auto-flipped when facing left. */
    protected void rect(Graphics2D g, int camX, int ox, int oy, int w, int h, Color c) {
        int dx = facingRight ? ox : width - ox - w;
        g.setColor(c);
        g.fillRect((int) x - camX + dx, (int) y + oy, w, h);
    }
}

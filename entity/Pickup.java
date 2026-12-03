package sugilanon.entity;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.player.*;

/**
 * ABSTRACTION: anything an enemy can drop. Falls with gravity, can be magnetised to Bokbok.
 * Children only define what happens on collect().
 */
public abstract class Pickup extends Entity {
    private int age;

    protected Pickup(double x, double y, int w, int h) { super(x, y, w, h, 1); }

    public void launch(double vx, double vy) { this.vx = vx; this.vy = vy; }

    protected boolean canCollect(Player p) { return true; }
    protected double magnetRange() { return 0; }
    protected abstract void collect(World world, Player p);
    protected int getAge() { return age; }
    /** Called every frame (used for sparkle trails). */
    protected void onTick(World world) { }

    /** The sound of collecting this kind of pickup. */
    protected Cue pickupCue() { return Cue.PICKUP; }

    @Override public int getDrawOrder() { return 3; }

    @Override
    public void update(World world) {
        age++;
        onTick(world);
        Player p = world.getPlayer();
        if (magnetRange() > 0 && age > 15 && distanceTo(p) < magnetRange() && canCollect(p)) {
            double dx = p.getCenterX() - getCenterX(), dy = p.getCenterY() - getCenterY();
            double d = Math.max(1, Math.hypot(dx, dy));
            setX(getX() + dx / d * 2.8);
            setY(getY() + dy / d * 2.8);
        } else {
            applyPhysics(world.getLevel(), true);
            if (onGround) vx *= 0.8;
        }
        if (canCollect(p) && getBounds().intersects(p.getBounds())) {
            collect(world, p);
            p.getStats().add(StatType.PICKUP);
            GameAudio.play(pickupCue());
            setHealth(0);
        }
    }
}

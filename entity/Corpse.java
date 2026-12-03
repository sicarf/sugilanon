package sugilanon.entity;

import sugilanon.world.*;
import sugilanon.art.*;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

/**
 * What is left of a monster when it dies: it plays its death animation, then fades away.
 * It is only a picture - it never touches the game rules.
 */
public final class Corpse {
    /** STAY = plays frames in place, FALL = drops to the ground (flyers), TOPPLE = falls over, RISE = drifts up (ghosts). */
    public enum Mode { STAY, FALL, TOPPLE, RISE }

    private final Sprite sprite;
    private final int[] frames;
    private final double x;
    private double y, vy;
    private final boolean faceRight;
    private final Mode mode;
    private int age;
    private double scale = 1.0;

    /** Draws the picture this many times bigger (the same as the monster was). */
    public Corpse scaled(double s) { this.scale = s; return this; }

    public Corpse(Sprite sprite, int[] frames, double x, double y, boolean faceRight, Mode mode) {
        this.sprite = sprite;
        this.frames = frames.clone();
        this.x = x;
        this.y = y;
        this.faceRight = faceRight;
        this.mode = mode;
    }

    public void update(World world) {
        age++;
        if (mode == Mode.FALL) {
            vy = Math.min(vy + 0.25, 5);
            double bottom = y + sprite.getHeightUnits() * scale;
            if (!world.getLevel().collides(x + sprite.getWidthUnits() * scale / 2 - 1, bottom, 2, vy + 1)) y += vy; else vy = 0;
        } else if (mode == Mode.RISE) {
            y -= 0.22;
        }
    }

    public boolean isDone() { return age > 115; }

    public void draw(Graphics2D g, int camX) {
        int frame = frames[Math.min(frames.length - 1, age / 7)];
        float alpha = age < 70 ? 1f : Math.max(0f, 1f - (age - 70) / 45f);
        Composite oldC = g.getComposite();
        AffineTransform oldT = g.getTransform();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        if (mode == Mode.TOPPLE) {                                    // falls over around its feet
            double angle = Math.min(Math.PI / 2, age * 0.09) * (faceRight ? 1 : -1);
            g.rotate(angle, x - camX + sprite.getWidthUnits() * scale / 2, y + sprite.getHeightUnits() * scale);
        }
        sprite.draw(g, x - camX, y, frame, faceRight, false, scale);
        g.setTransform(oldT);
        g.setComposite(oldC);
    }
}

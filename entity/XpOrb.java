package sugilanon.entity;

import sugilanon.audio.*;
import sugilanon.world.*;
import sugilanon.player.*;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;

/** A glowing orb of experience. Flies to Bokbok when he is close. */
public class XpOrb extends Pickup {
    private final int value;

    public XpOrb(double x, double y, int value) { super(x, y, 5, 5); this.value = value; }

    @Override protected double magnetRange() { return 60; }
    @Override protected Cue pickupCue() { return Cue.XP_ORB; }

    @Override
    protected void onTick(World world) {
        if (getAge() % 6 == 0) world.getParticles().sparkle(getCenterX(), getCenterY(), new Color(255, 230, 120));
    }

    @Override
    protected void collect(World world, Player p) {
        p.gainXp(value);
        world.getParticles().text(p.getCenterX(), p.getY() - 6, "+" + value + " XP", new Color(255, 230, 90));
    }

    @Override
    public void draw(Graphics2D g, int camX) {
        Sprite s = SpriteBank.xpOrb();
        s.draw(g, getX() - camX + (getWidth() - s.getWidthUnits()) / 2.0, getY() + (getHeight() - s.getHeightUnits()) / 2.0,
                getAge() / 8, true, false);
    }
}

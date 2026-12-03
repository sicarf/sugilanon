package sugilanon.entity;

import sugilanon.world.*;
import sugilanon.player.*;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;

/** Blue potion: adds one mana potion (press X to drink). */
public class ManaPotionPickup extends Pickup {
    public ManaPotionPickup(double x, double y) { super(x, y, 6, 8); }

    @Override protected double magnetRange() { return 22; }
    @Override protected boolean canCollect(Player p) { return p.getManaPotions() < Player.MAX_POTIONS; }

    @Override
    protected void collect(World world, Player p) {
        p.addManaPotion();
        world.getParticles().text(p.getCenterX(), p.getY() - 6, "Mana potion", new Color(110, 160, 255));
    }

    @Override
    public void draw(Graphics2D g, int camX) {
        Sprite s = SpriteBank.manaPotion();
        double bob = Math.sin(getAge() * 0.15) * 0.6;
        s.draw(g, getX() - camX + (getWidth() - s.getWidthUnits()) / 2.0, getY() + (getHeight() - s.getHeightUnits()) / 2.0 + bob,
                0, true, false);
    }
}

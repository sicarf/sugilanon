package sugilanon.entity;

import sugilanon.world.*;
import sugilanon.player.*;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;

/** Red potion: adds one HP potion to Bokbok's belt (press Z to drink). */
public class HpPotionPickup extends Pickup {
    public HpPotionPickup(double x, double y) { super(x, y, 6, 8); }

    @Override protected double magnetRange() { return 22; }
    @Override protected boolean canCollect(Player p) { return p.getHpPotions() < Player.MAX_POTIONS; }

    @Override
    protected void collect(World world, Player p) {
        p.addHpPotion();
        world.getParticles().text(p.getCenterX(), p.getY() - 6, "HP potion", new Color(255, 110, 120));
    }

    @Override
    public void draw(Graphics2D g, int camX) {
        Sprite s = SpriteBank.hpPotion();
        double bob = Math.sin(getAge() * 0.15) * 0.6;
        s.draw(g, getX() - camX + (getWidth() - s.getWidthUnits()) / 2.0, getY() + (getHeight() - s.getHeightUnits()) / 2.0 + bob,
                0, true, false);
    }
}

package sugilanon.enemy;

import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;

/** Tutorial target: stands still, never hurts, always drops potions so you can learn to pick them up. */
public class TrainingDummy extends Enemy {
    public TrainingDummy(double x, double y) { super("Training Dummy", x, y, 12, 22, 3, 0, 5); }

    @Override public double getWeakness(DamageType t) { return 1.0; }
    @Override public Color getBloodColor() { return new Color(214, 170, 96); }   // straw flies out
    @Override protected int getStunFrames() { return 0; }
    @Override protected double hpDropChance() { return 1.0; }
    @Override protected double manaDropChance() { return 1.0; }

    @Override
    protected void behave(World w) { applyPhysics(w.getLevel(), true); }

    @Override
    public void draw(Graphics2D g, int camX) {
        drawSprite(g, camX, SpriteBank.dummy(), 0, true);
    }
}

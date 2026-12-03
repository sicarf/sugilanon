package sugilanon.enemy;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;

import java.awt.Color;
import java.awt.Graphics2D;

public class Sigbin extends Enemy {
    //                          name     x  y  width height hp touchDmg xp
    public Sigbin(double x, double y) { super("Sigbin", x, y, 16, 12, 5, 1, 12); }

    @Override public Cue getAlertCue() { return Cue.WOLF_ALERT; }
    @Override protected Cue getAttackCue() { return Cue.WOLF_BITE; }

    @Override
    public double getWeakness(DamageType t) {
        switch (t) {
            case HOLY_WATER: return 1.5;     // takes 50% more damage
            case GARLIC:     return 0.5;     // takes half damage
            default:         return 1.0;
        }
    }

    @Override
    protected void behave(World w) {
        if (aware(w, 130)) chase(w, 1.0);    // sees Bokbok -> runs at him
        else patrol(w, 0.4);                 // otherwise walks back and forth
    }

    @Override
    public void draw(Graphics2D g, int camX) {
        // rect(g, camX, offsetX, offsetY, width, height, color)
        rect(g, camX, 0, 3, 12, 7, tint(new Color(45, 35, 40)));
        rect(g, camX, 10, 1, 6, 6, tint(new Color(60, 45, 50)));
        rect(g, camX, 11, 0, 2, 2, tint(new Color(30, 25, 30)));
        rect(g, camX, 13, 3, 1, 1, Color.RED);
        rect(g, camX, 1, 10, 3, 2, tint(new Color(30, 25, 30)));
        rect(g, camX, 8, 10, 3, 2, tint(new Color(30, 25, 30)));
    }
}
package sugilanon.enemy;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.player.*;
import sugilanon.art.*;

import java.awt.Graphics2D;

/** Baboy ramo (wild boar): patrols, then charges in a straight line, then rests. */
public class BaboyRamo extends Enemy {
    private int charge, rest;

    public BaboyRamo(double x, double y) { super("Baboy Ramo", x, y, 19, 11, 6, 1, 12, 1.0); useSheet("WildBoar", "walk", 1.7); }

    @Override public Cue getAlertCue() { return Cue.BOAR_CHARGE; }
    @Override protected Cue[] getIdleCues() { return new Cue[] { Cue.BOAR_IDLE }; }
    @Override protected Cue getHurtCue() { return Cue.BOAR_HURT; }
    @Override public Cue getDeathCue() { return Cue.BOAR_DEATH; }
    @Override protected Cue getAttackCue() { return Cue.WOLF_BITE; }

    @Override
    public double getWeakness(DamageType t) {
        switch (t) {
            case SWORD: return 1.5;
            case GARLIC: return 0.5;
            default: return 1.0;
        }
    }

    @Override
    protected void behave(World w) {
        Player p = w.getPlayer();
        if (rest > 0) {
            rest--;
            vx = 0;
            applyPhysics(w.getLevel(), true);
        } else if (charge > 0) {
            charge--;
            vx = facingRight ? 3.1 : -3.1;
            applyPhysics(w.getLevel(), true);
            if (hitWall || charge == 0) { charge = 0; rest = 40; }
        } else if (aware(w, 140) && Math.abs(p.getCenterY() - getCenterY()) < 20) {
            facingRight = p.getCenterX() > getCenterX();
            charge = 50;
        } else {
            patrol(w, 0.65);
        }
    }

    @Override
    protected void drawLegacy(Graphics2D g, int camX) {
        drawSprite(g, camX, SpriteBank.boar(), getAnimTick() / (Math.abs(vx) > 1.5 ? 4 : 10), true);
    }
}

package sugilanon.enemy;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.entity.*;
import sugilanon.player.*;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;

/** Multo: a screaming spirit that floats through walls toward Bokbok. Holy water makes it flee. */
public class Ghost extends Enemy {
    private int age;

    public Ghost(double x, double y) { super("Ghost", x, y, 11, 16, 3, 1, 8, 1.0); useSheet("Multo", "float", 1.6); }

    @Override public Cue getAlertCue() { return Cue.GHOST_ALERT; }
    @Override protected Cue[] getIdleCues() { return new Cue[] { Cue.GHOST_IDLE_1, Cue.GHOST_IDLE_2 }; }
    @Override protected Cue getHurtCue() { return Cue.GHOST_HURT; }
    @Override public Cue getDeathCue() { return Cue.GHOST_DEATH; }
    @Override protected Cue getAttackVoice() { return Cue.GHOST_ATTACK; }

    @Override
    public double getWeakness(DamageType t) {
        switch (t) {
            case HOLY_WATER: return 2.0;
            case GARLIC: return 0.5;
            default: return 1.0;
        }
    }

    @Override protected boolean usesGravity() { return false; }
    @Override protected boolean passesThroughWalls() { return true; }
    @Override public Color getBloodColor() { return new Color(170, 215, 255); }
    @Override public Color getAuraColor() { return new Color(140, 205, 255); }
    @Override public double getAuraRadius() { return 26; }

    /** Half see-through, and it flickers like a candle. */
    @Override protected float getSpriteAlpha() { return 0.74f + 0.12f * (float) Math.sin(getAnimTick() * 0.09); }

    @Override
    protected void behave(World w) {
        age++;
        Player p = w.getPlayer();
        double dx = p.getCenterX() - getCenterX(), dy = p.getCenterY() - getCenterY();
        double d = Math.hypot(dx, dy);
        markAware(w, d < range(160));
        if (d < range(160) && d > 0) {
            setX(getX() + dx / d * 0.85);
            setY(getY() + dy / d * 0.6);
            facingRight = dx > 0;
        }
        setY(getY() + Math.sin(age * 0.08) * 0.3);
    }

    @Override
    protected Corpse makeLegacyCorpse() {
        Sprite s = SpriteBank.ghost();
        double[] o = spriteOrigin(s, false);
        return new Corpse(s, MonsterArt.GHOST_DEATH, o[0], o[1], facingRight, Corpse.Mode.RISE);
    }

    @Override
    protected void drawLegacy(Graphics2D g, int camX) {
        int t = getAnimTick(), frame;
        if (isHurt()) frame = MonsterArt.GHOST_HURT[0];
        else if (isAttackPose()) frame = MonsterArt.pick(MonsterArt.GHOST_ATTACK, t / 6);
        else frame = MonsterArt.pick(MonsterArt.GHOST_FLOAT, t / 12);
        drawSprite(g, camX, SpriteBank.ghost(), frame, false);
    }
}

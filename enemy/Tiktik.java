package sugilanon.enemy;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.entity.*;
import sugilanon.player.*;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Tiktik: the long-tongued, hairy night-stalker whose clicking "tik-tik-tik" warns of an aswang nearby.
 * It scuttles low, then LEAPS at Bokbok. Garlic and salt hurt it.
 */
public class Tiktik extends Enemy {
    private int cooldown = 40, leap;
    private double leapVx;

    public Tiktik(double x, double y) { super("Tiktik", x, y, 13, 11, 5, 1, 14, 1.0); useSheet("Tiktik", "fly", 1.6); }

    @Override
    public double getWeakness(DamageType t) {
        switch (t) {
            case GARLIC: return 1.5;
            case HOLY_WATER: return 1.2;
            default: return 1.0;
        }
    }

    @Override protected boolean isMovingNow() { return leap > 0 || super.isMovingNow(); }     // wings open during the pounce

    @Override public Color getBloodColor() { return new Color(150, 20, 40); }
    @Override public Color getAuraColor() { return new Color(220, 100, 70); }
    @Override public double getAuraRadius() { return 20; }

    @Override protected int getFlapPeriod() { return 26; }
    @Override protected Cue[] getIdleCues() { return new Cue[] { Cue.TIKTIK_IDLE }; }
    @Override protected Cue getHurtCue() { return Cue.TIKTIK_HURT; }
    @Override public Cue getDeathCue() { return Cue.TIKTIK_DEATH; }
    @Override protected Cue getAttackCue() { return Cue.WOLF_BITE; }

    /** The tik-tik-tik clicking, and a shriek. */
    @Override
    protected void onAlerted(World w) {
        w.getParticles().text(getCenterX(), getY() - 6, "TIK-TIK!", new Color(255, 160, 70));
        w.getParticles().ring(getCenterX(), getCenterY(), new Color(255, 150, 70), 14, 14);
        GameAudio.playAt(Cue.TIKTIK_CALL, getCenterX(), getCenterY());
    }

    @Override
    protected void behave(World w) {
        if (cooldown > 0) cooldown--;
        Player p = w.getPlayer();
        if (leap > 0) {                                           // in the middle of a pounce
            leap--;
            vx = leapVx;
            applyPhysics(w.getLevel(), true);
            if (hitWall || (onGround && leap < 40)) leap = 0;
            return;
        }
        if (aware(w, 150)) {
            double dx = p.getCenterX() - getCenterX();
            facingRight = dx > 0;
            if (onGround && cooldown == 0 && Math.abs(dx) < 80 && Math.abs(dx) > 18) {
                leapVx = facingRight ? 3.1 : -3.1;              // POUNCE
                vy = -4.2;
                leap = 46;
                cooldown = 70;
                applyPhysics(w.getLevel(), true);
                return;
            }
            chase(w, 1.55);
        } else {
            patrol(w, 0.8);
        }
    }

    @Override
    protected Corpse makeLegacyCorpse() {
        Sprite s = SpriteBank.tiktik();
        double[] o = spriteOrigin(s, true);
        return new Corpse(s, MonsterArt.TIKTIK_DEATH, o[0], o[1], facingRight, Corpse.Mode.TOPPLE);
    }

    @Override
    protected void drawLegacy(Graphics2D g, int camX) {
        int t = getAnimTick(), frame;
        if (isHurt()) frame = MonsterArt.TIKTIK_HURT[0];
        else if (leap > 0) frame = MonsterArt.TIKTIK_LEAP[0];
        else if (isAttackPose()) frame = MonsterArt.pick(MonsterArt.TIKTIK_ATTACK, t / 6);   // tongue lashing
        else if (Math.abs(vx) > 0.3) frame = MonsterArt.pick(MonsterArt.TIKTIK_CRAWL, t / 5);
        else frame = MonsterArt.pick(t % 240 < 200 ? MonsterArt.TIKTIK_IDLE : MonsterArt.TIKTIK_TAUNT, t / 12);
        drawSprite(g, camX, SpriteBank.tiktik(), frame, true);
    }
}

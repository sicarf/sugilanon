package sugilanon.enemy;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.entity.*;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;

/** Tikbalang: a muscular, horse-headed trickster that runs fast and jumps. Weak to the Panday's sword. */
public class Tikbalang extends Enemy {
    private int timer;

    public Tikbalang(double x, double y) { super("Tikbalang", x, y, 11, 21, 9, 1, 16, 1.0); useSheet("Tikbalang", "walk", 1.55); }

    @Override public Cue getAlertCue() { return Cue.TIKBALANG_NEIGH; }
    @Override protected Cue[] getIdleCues() { return new Cue[] { Cue.TIKBALANG_IDLE }; }
    @Override protected Cue getHurtCue() { return Cue.TIKBALANG_HURT; }
    @Override public Cue getDeathCue() { return Cue.TIKBALANG_DEATH; }
    @Override protected Cue getAttackVoice() { return Cue.TIKBALANG_ATTACK; }

    @Override
    public double getWeakness(DamageType t) {
        switch (t) {
            case SWORD: return 1.3;
            case GARLIC: return 0.5;
            default: return 1.0;
        }
    }

    @Override public Color getAuraColor() { return new Color(255, 170, 60); }
    @Override public double getAuraRadius() { return 22; }

    @Override
    protected void behave(World w) {
        timer++;
        if (aware(w, 170)) {
            if (onGround && timer % 55 == 0) vy = -5.0;
            chase(w, 1.8);
        } else {
            patrol(w, 0.8);
        }
    }

    @Override
    protected Corpse makeLegacyCorpse() {
        Sprite s = SpriteBank.tikbalang();
        double[] o = spriteOrigin(s, true);
        return new Corpse(s, MonsterArt.TIKBALANG_DEATH, o[0], o[1], facingRight, Corpse.Mode.TOPPLE);
    }

    @Override
    protected void drawLegacy(Graphics2D g, int camX) {
        int t = getAnimTick(), frame;
        if (isHurt()) frame = MonsterArt.TIKBALANG_HURT[0];
        else if (!onGround) frame = MonsterArt.TIKBALANG_JUMP[0];
        else if (isAttackPose()) frame = MonsterArt.pick(MonsterArt.TIKBALANG_ATTACK, t / 5);   // punching
        else if (Math.abs(vx) > 0.9) frame = MonsterArt.pick(MonsterArt.TIKBALANG_RUN, t / 5);
        else frame = MonsterArt.pick(MonsterArt.TIKBALANG_IDLE, t / 12);
        drawSprite(g, camX, SpriteBank.tikbalang(), frame, true);
    }
}

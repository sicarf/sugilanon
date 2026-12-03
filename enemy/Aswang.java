package sugilanon.enemy;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.entity.*;
import sugilanon.player.*;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;

/** Aswang: a gaunt, shape-shifting ghoul that hunts by night. Garlic hurts it badly. */
public class Aswang extends Enemy {
    public Aswang(double x, double y) { super("Aswang", x, y, 11, 18, 4, 1, 10, 1.0); useSheet("Aswang", "walk", 1.7); }

    @Override public Cue getAlertCue() { return Cue.ASWANG_ALERT; }
    @Override protected Cue[] getIdleCues() { return new Cue[] { Cue.ASWANG_IDLE_1, Cue.ASWANG_IDLE_2 }; }
    @Override protected Cue getHurtCue() { return Cue.ASWANG_HURT; }
    @Override public Cue getDeathCue() { return Cue.ASWANG_DEATH; }
    @Override protected Cue getAttackVoice() { return Cue.ASWANG_ATTACK; }

    @Override
    public double getWeakness(DamageType t) { return t == DamageType.GARLIC ? 2.0 : 1.0; }

    @Override public Color getAuraColor() { return new Color(210, 50, 40); }
    @Override public double getAuraRadius() { return 20; }

    @Override
    protected void behave(World w) {
        if (aware(w, 140)) chase(w, 1.2);
        else patrol(w, 0.65);
    }

    @Override
    protected Corpse makeLegacyCorpse() {
        Sprite s = SpriteBank.aswang();
        double[] o = spriteOrigin(s, true);
        return new Corpse(s, MonsterArt.ASWANG_DEATH, o[0], o[1], facingRight, Corpse.Mode.STAY);
    }

    @Override
    protected void drawLegacy(Graphics2D g, int camX) {
        int t = getAnimTick(), frame;
        if (isHurt()) frame = MonsterArt.ASWANG_HURT[0];
        else if (isAttackPose()) frame = MonsterArt.pick(MonsterArt.ASWANG_ATTACK, t / 5);   // lunging claws
        else if (Math.abs(vx) > 0.55) frame = MonsterArt.pick(MonsterArt.ASWANG_RUN, t / 4);  // hunting
        else frame = MonsterArt.pick(MonsterArt.ASWANG_WALK, t / 9);                            // shambling
        drawSprite(g, camX, SpriteBank.aswang(), frame, true);
    }
}

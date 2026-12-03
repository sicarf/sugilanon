package sugilanon.enemy;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.entity.*;
import sugilanon.player.*;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;

/** Manananggal: a winged, severed torso that hovers, then dive-bombs Bokbok. Garlic is its weakness. */
public class Manananggal extends Enemy {
    private int timer;
    private boolean diving;
    private double diveX, diveY;

    public Manananggal(double x, double y) { super("Manananggal", x, y, 16, 11, 5, 1, 14, 1.0); useSheet("Manananggal", "fly", 1.7); }

    @Override public Cue getAlertCue() { return Cue.ASWANG_ALERT; }
    @Override protected Cue[] getIdleCues() { return new Cue[] { Cue.MANANANGGAL_IDLE }; }
    @Override protected Cue getHurtCue() { return Cue.MANANANGGAL_HURT; }
    @Override public Cue getDeathCue() { return Cue.MANANANGGAL_DEATH; }
    @Override protected Cue getAttackVoice() { return Cue.MANANANGGAL_ATTACK; }
    @Override protected int getFlapPeriod() { return 36; }

    @Override
    public double getWeakness(DamageType t) { return t == DamageType.GARLIC ? 2.0 : 1.0; }

    @Override protected boolean usesGravity() { return false; }
    @Override public Color getAuraColor() { return new Color(190, 60, 210); }
    @Override public double getAuraRadius() { return 26; }

    @Override
    protected void behave(World w) {
        timer++;
        Player p = w.getPlayer();
        markAware(w, distanceTo(p) < range(220));
        if (!diving) {
            if (distanceTo(p) < range(220)) {
                double tx = p.getCenterX() + Math.sin(timer * 0.04) * 50;
                setX(getX() + clamp(tx - getCenterX(), -1.4, 1.4));
                setY(getY() + clamp(35 - getY(), -1.2, 1.2));
                facingRight = p.getCenterX() > getCenterX();
                if (timer > 100) {
                    diving = true; timer = 0;
                    diveX = p.getCenterX(); diveY = p.getCenterY();
                    w.getParticles().ring(getCenterX(), getCenterY(), new Color(190, 60, 210), 16, 12);   // screech
                }
            } else {
                setY(getY() + Math.sin(timer * 0.05) * 0.3);
            }
        } else {
            double dx = diveX - getCenterX(), dy = diveY - getCenterY();
            double d = Math.hypot(dx, dy);
            if (d < 4 || timer > 70) { diving = false; timer = 0; }
            else { setX(getX() + dx / d * 3.3); setY(getY() + dy / d * 3.3); }
        }
    }

    @Override
    protected Corpse makeLegacyCorpse() {
        Sprite s = SpriteBank.manananggal();
        double[] o = spriteOrigin(s, false);
        return new Corpse(s, MonsterArt.MANANANGGAL_DEATH, o[0], o[1], facingRight, Corpse.Mode.FALL);
    }

    @Override
    protected void drawLegacy(Graphics2D g, int camX) {
        int t = getAnimTick(), frame;
        if (isHurt()) frame = MonsterArt.MANANANGGAL_HURT[0];
        else if (diving) frame = MonsterArt.pick(MonsterArt.MANANANGGAL_DIVE, t / 5);      // wings swept back
        else frame = MonsterArt.pick(MonsterArt.MANANANGGAL_FLY, t / 5);                      // flapping
        drawSprite(g, camX, SpriteBank.manananggal(), frame, false);
    }
}

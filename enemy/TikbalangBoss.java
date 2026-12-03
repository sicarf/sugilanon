package sugilanon.enemy;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.entity.*;
import sugilanon.player.*;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

/**
 * BOSS of level 4 - the Tikbalang Lord, a towering, burning-eyed horse demon that fights Bokbok 1 v 1.
 * It has three skills:
 *   1. KICK        - if Bokbok gets too close it winds up and kicks him far away.
 *   2. BALIKTAD    - a curse: the world flips upside-down and Bokbok's left/right keys are reversed for a while.
 *   3. SOIL WAVE   - it slams the ground and sends a wave of earth racing along the floor (jump it!).
 * It rages at half health: faster, shorter pauses, and the soil wave comes twice.
 */
public class TikbalangBoss extends Enemy {
    private enum Move { NONE, KICK, WAVE, CURSE }

    private static final int KICK_WINDUP = 20, KICK_STRIKE = 12, KICK_RECOVER = 14;
    private static final int WAVE_WINDUP = 34, WAVE_RECOVER = 26;
    private static final int CURSE_WINDUP = 46, CURSE_RECOVER = 24;
    public static final int CURSE_FRAMES = 360;

    private final Random rng = new Random();
    private Move move = Move.NONE;
    private int moveTimer, specialCd = 150, kickCd = 0, landed, nextWave, wavesLeft, lastSpecial;
    private boolean airborne, kickHit, announced;
    private double moveDir = 1;

    public TikbalangBoss(double x, double y) { super("Tikbalang", x, y, 24, 40, 46, 1, 70, 1.0); useSheet("TikbalangBlack", "walk", 1.0, 3); }

    @Override
    public double getWeakness(DamageType t) {
        switch (t) {
            case SWORD: return 1.5;
            case GARLIC: return 0.5;
            default: return 1.0;
        }
    }

    @Override public boolean isBoss() { return true; }
    @Override protected Cue getStepCue() { return Cue.TIKBALANG_STOMP; }
    @Override public Cue getAlertCue() { return Cue.TIKBALANG_NEIGH; }
    @Override protected Cue[] getIdleCues() { return new Cue[] { Cue.TIKBALANG_IDLE }; }
    @Override protected Cue getHurtCue() { return Cue.TIKBALANG_HURT; }
    @Override public Cue getDeathCue() { return Cue.TIKBALANG_DEATH; }
    @Override protected int getStunFrames() { return 0; }
    @Override protected double hpDropChance() { return 1.0; }
    @Override protected double manaDropChance() { return 1.0; }
    @Override protected double attackRange() { return 0; }
    @Override public Color getAuraColor() { return enraged() ? new Color(255, 40, 30) : new Color(255, 120, 40); }
    @Override public double getAuraRadius() { return 60; }
    @Override public Color getBloodColor() { return new Color(120, 10, 20); }

    private boolean enraged() { return getHealth() < getMaxHealth() / 2; }
    /** 0..1 - how far through the current skill we are (used by the drawing code). */
    public boolean isCasting() { return move != Move.NONE; }
    public boolean isEnraged() { return enraged(); }

    @Override
    protected void onAlerted(World w) {
        w.getParticles().text(getCenterX(), getY() - 10, "NEIIIGH!", new Color(255, 120, 60));
        w.getParticles().ring(getCenterX(), getCenterY(), new Color(255, 120, 60), 56, 30);
        w.getParticles().ring(getCenterX(), getCenterY(), Color.WHITE, 32, 20);
        w.shake(12);
        GameAudio.playAt(Cue.TIKBALANG_NEIGH, getCenterX(), getCenterY());
    }

    // ------------------------------------------------------------------ brain
    @Override
    protected void behave(World w) {
        Player p = w.getPlayer();
        markAware(w, distanceTo(p) < 260 || announced);
        announced = announced || distanceTo(p) < 260;
        if (!announced) { applyPhysics(w.getLevel(), true); return; }
        if (kickCd > 0) kickCd--;
        if (landed > 0) landed--;

        if (move != Move.NONE) {
            runMove(w, p);
        } else {
            decide(w, p);
        }
        if (onGround && airborne) {                          // heavy landing
            double fx = getCenterX(), fy = getY() + getHeight();
            w.getParticles().ring(fx, fy, new Color(230, 150, 90), 50, 22);
            w.getParticles().dust(fx - 8, fy, -1, 5);
            w.getParticles().dust(fx + 8, fy, 1, 5);
            w.shake(6);
            landed = 8;
        }
        airborne = !onGround;
    }

    private void decide(World w, Player p) {
        double dx = p.getCenterX() - getCenterX(), dist = Math.abs(dx);
        facingRight = dx > 0;
        if (specialCd > 0) specialCd--;

        if (dist < 44 && Math.abs(p.getCenterY() - getCenterY()) < 26 && kickCd == 0) { start(Move.KICK); return; }   // skill 1: too close!
        if (specialCd == 0) {
            Move pick;
            boolean cursed = p.getReversedFrames() > 0;
            double r = rng.nextDouble();
            if (!cursed && lastSpecial != 2 && r < 0.4) pick = Move.CURSE;                  // skill 2
            else if (dist > 50) pick = Move.WAVE;                                          // skill 3
            else pick = lastSpecial == 1 ? Move.CURSE : Move.WAVE;
            if (pick == Move.CURSE && cursed) pick = Move.WAVE;
            start(pick);
            return;
        }
        // keep a threatening distance, occasionally leap
        double speed = enraged() ? 1.3 : 0.85;
        if (dist > 34) {
            if (onGround && rng.nextInt(enraged() ? 70 : 110) == 0) vy = -5.2;
            chase(w, speed);
        } else {
            vx = 0;
            applyPhysics(w.getLevel(), true);
        }
    }

    private void start(Move m) {
        move = m;
        moveTimer = 0;
        kickHit = false;
        wavesLeft = 0;
    }

    private void runMove(World w, Player p) {
        moveTimer++;
        vx = 0;
        switch (move) {
            case KICK: doKick(w, p); break;
            case WAVE: doWave(w, p); break;
            default:   doCurse(w, p); break;
        }
        applyPhysics(w.getLevel(), true);
    }

    // ---- skill 1: kick -----------------------------------------------------------------
    private void doKick(World w, Player p) {
        int windup = enraged() ? 13 : KICK_WINDUP;
        if (moveTimer == 1) {
            facingRight = p.getCenterX() > getCenterX();
            moveDir = facingRight ? 1 : -1;
            w.getParticles().text(getCenterX(), getY() - 8, "!", new Color(255, 60, 40));
            w.getParticles().ring(getCenterX(), getCenterY(), new Color(255, 80, 40), 22, 14);
            GameAudio.playAt(Cue.TIKBALANG_NEIGH, getCenterX(), getCenterY());
        }
        if (moveTimer < windup) {
            if (moveTimer % 4 == 0) w.getParticles().sparkle(getCenterX() + moveDir * 6, getY() + getHeight() - 6, new Color(255, 120, 40));
            vx = -moveDir * 0.25;                                              // coils back
            return;
        }
        if (moveTimer == windup) {                                              // the kick lands
            w.getParticles().slash(getCenterX() + moveDir * 14, getCenterY() + 6, facingRight, 22, new Color(255, 150, 60));
            w.getParticles().fx("wind", getCenterX() + moveDir * 22, getCenterY() + 4, 2.2, !facingRight);
            w.shake(8);
            GameAudio.playAt(Cue.TIKBALANG_STOMP, getCenterX() + moveDir * 14, getCenterY());
            GameAudio.playAt(Cue.CLAW_SWIPE, getCenterX() + moveDir * 14, getCenterY());
            if (!kickHit) {
                double reach = 46, x0 = moveDir > 0 ? getCenterX() : getCenterX() - reach;
                boolean inReach = p.getBounds().intersects(new java.awt.Rectangle((int) x0, (int) getY() + 6, (int) reach, getHeight() - 6));
                if (inReach && w.hurtPlayer(2, getCenterX(), 4.2, -3.8)) {
                    kickHit = true;
                    w.getParticles().text(p.getCenterX(), p.getY() - 10, "KICKED!", new Color(255, 120, 60));
                    w.getParticles().ring(p.getCenterX(), p.getCenterY(), Color.WHITE, 24, 14);
                    w.shake(14);
                }
            }
        }
        if (moveTimer >= windup + KICK_STRIKE + KICK_RECOVER) { move = Move.NONE; kickCd = enraged() ? 50 : 80; }
    }

    // ---- skill 3: soil wave -----------------------------------------------------------
    private void doWave(World w, Player p) {
        int windup = enraged() ? 26 : WAVE_WINDUP;
        if (moveTimer == 1) {
            facingRight = p.getCenterX() > getCenterX();
            moveDir = facingRight ? 1 : -1;
            w.getParticles().text(getCenterX(), getY() - 8, "SOIL WAVE!", new Color(220, 150, 90));
            GameAudio.playAt(Cue.TIKBALANG_NEIGH, getCenterX(), getCenterY());
        }
        if (moveTimer < windup) {
            if (moveTimer % 5 == 0) {                                          // the earth trembles
                w.getParticles().dust(getCenterX() + moveDir * 10, getY() + getHeight(), (int) moveDir, 2);
                w.shake(3);
            }
            return;
        }
        if (moveTimer == windup) {                                              // SLAM
            wavesLeft = enraged() ? 2 : 1;
            nextWave = 0;
            w.getParticles().ring(getCenterX() + moveDir * 12, getY() + getHeight(), new Color(210, 130, 70), 46, 22);
            w.getParticles().burst(getCenterX() + moveDir * 14, getY() + getHeight() - 2, new Color(160, 96, 60), 22, 2.6);
            w.getParticles().fx("dust", getCenterX() + moveDir * 14, getY() + getHeight() - 6, 3.0);
            w.shake(12);
            GameAudio.playAt(Cue.TIKBALANG_STOMP, getCenterX() + moveDir * 14, getCenterY());
            GameAudio.playAt(Cue.SOIL_WAVE, getCenterX() + moveDir * 14, getCenterY());
        }
        if (wavesLeft > 0 && moveTimer >= windup + nextWave) {
            double sx = moveDir > 0 ? getX() + getWidth() - 4 : getX() - 18;
            w.addHazard(new SoilWave(sx, getY() + getHeight() - 13, moveDir, enraged() ? 2.2 : 1.7, 1, 150));
            wavesLeft--;
            nextWave += 28;
        }
        if (moveTimer >= windup + WAVE_RECOVER + (enraged() ? 28 : 0)) {
            move = Move.NONE;
            lastSpecial = 1;
            specialCd = enraged() ? 85 : 140;
        }
    }

    // ---- skill 2: curse (reverse world + controls) ------------------------------------
    private void doCurse(World w, Player p) {
        int windup = enraged() ? 34 : CURSE_WINDUP;
        if (moveTimer == 1) {
            facingRight = p.getCenterX() > getCenterX();
            w.getParticles().text(getCenterX(), getY() - 8, "BALIKTAD...", new Color(200, 120, 255));
            GameAudio.play(Cue.CURSE_CAST);
        }
        if (moveTimer < windup) {
            double a = moveTimer * 0.35;                                       // purple spirits swirl up
            for (int k = 0; k < 2; k++)
                w.getParticles().sparkle(getCenterX() + Math.cos(a + k * Math.PI) * 14, getY() + getHeight() * 0.5 + Math.sin(a * 1.3 + k) * 12, new Color(200, 110, 255));
            if (moveTimer % 10 == 0) w.getParticles().ring(getCenterX(), getCenterY(), new Color(180, 90, 255), 30, 18);
            return;
        }
        if (moveTimer == windup) {
            w.curse(CURSE_FRAMES);
            w.getParticles().ring(getCenterX(), getCenterY(), new Color(200, 120, 255), 90, 34);
            w.getParticles().ring(p.getCenterX(), p.getCenterY(), new Color(200, 120, 255), 40, 24);
            w.getParticles().text(p.getCenterX(), p.getY() - 12, "REVERSED!", new Color(220, 150, 255));
            w.shake(14);
        }
        if (moveTimer >= windup + CURSE_RECOVER) {
            move = Move.NONE;
            lastSpecial = 2;
            specialCd = enraged() ? 110 : 170;
        }
    }

    // ------------------------------------------------------------------ looks
    @Override
    public void draw(Graphics2D g, int camX) {
        CreatureSheet cs = getCreature();
        int t = getAnimTick(), frame;
        CreatureSheet.Clip atk = cs.clip("attack"), hurt = cs.clip("hurt");
        int windup = move == Move.KICK ? (enraged() ? 13 : KICK_WINDUP) : move == Move.WAVE ? (enraged() ? 26 : WAVE_WINDUP) : (enraged() ? 34 : CURSE_WINDUP);
        if (isHurt() && move == Move.NONE) frame = hurt.start + (t / 4) % hurt.count;
        else if (move == Move.KICK) frame = moveTimer < windup ? atk.start + 2 : (moveTimer < windup + 5 ? atk.start + 4 : atk.start + 5);   // crouch, kick up, kick through
        else if (move == Move.WAVE) frame = moveTimer < windup ? atk.start + 1 : atk.start + 2;                                          // gathers power, slams down
        else if (move == Move.CURSE) frame = atk.start;                                                                                  // arms wide, chanting
        else if (!onGround) frame = atk.start + 3;                                                                                       // leaping
        else if (landed > 0) frame = atk.start + 2;
        else if (Math.abs(vx) > 0.4) frame = cs.clip("walk").frameAt(enraged() ? (int) (t * 1.6) : t);
        else frame = cs.clip("idle").frameAt(t);

        Sprite body = cs.getSprite();
        double[] o = spriteOrigin(body, true);
        double x = o[0] - camX, y = o[1];
        if (move != Move.NONE && moveTimer < windup && !isHurt()) x += ((t / 2) % 2 == 0 ? 0.6 : -0.6);   // trembling with power while winding up
        drawSprite(g, camX, body, frame, true);
    }
}

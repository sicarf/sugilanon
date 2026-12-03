package sugilanon.enemy;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.entity.*;
import sugilanon.player.*;
import sugilanon.art.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * FINAL BOSS - the Kapre, a giant cigar-smoking tree spirit (drawn 3x big, like the Tikbalang Lord).
 * Skills:
 *   0. ROCK THROW  - lifts a boulder and hurls it at Bokbok (jump it or dash through it).
 *   1. HULK SMASH  - roars, raises a boulder, leaps high and slams the ground: a crushing blast plus two shockwaves.
 *   2. SMOKE       - blows thick cigar smoke that blinds Bokbok for 3 seconds. The Kapre VANISHES in the smoke
 *                    and aswang, tiktik and manananggal rise up to attack. Then he comes back.
 *   3. HORDE       - at half health he vanishes completely and calls a whole army. Defeat them all to make him return, angrier.
 */
public class Kapre extends Enemy {
    private enum Move { NONE, SMASH, SMOKE, THROW }
    /** Extra pictures added after the clips in KapreSheet.png */
    private static final int POSE_SLAM = 30, POSE_SWEEP = 31, POSE_KICK = 32;

    public static final int SMOKE_FRAMES = 180;                       // 3 seconds
    private static final int SMASH_WINDUP = 24, SMOKE_WINDUP = 32, HORDE_TIMEOUT = 1800;

    private final Random rng = new Random();
    private final List<Enemy> minions = new ArrayList<>();
    private Move move = Move.NONE;
    private int moveTimer, specialCd = 80, landed, lastSpecial, smashTargetX, smashesLeft, hordeTimer, sweepTimer, sweepCd;
    private boolean announced, airborne, vanished, hordeStarted, hordeActive, smashAir;
    private double fade = 1.0;                                         // 1 = fully visible, 0 = gone

    public Kapre(double x, double y) { super("Kapre", x, y, 28, 38, 110, 3, 150, 1.0); useSheet("Kapre", "walk", 1.0, 3); }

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
    @Override public Cue getAlertCue() { return Cue.KAPRE_ROAR; }
    @Override protected Cue[] getIdleCues() { return new Cue[] { Cue.KAPRE_IDLE, Cue.KAPRE_LAUGH }; }
    @Override protected Cue getHurtCue() { return Cue.KAPRE_HURT; }
    @Override public Cue getDeathCue() { return Cue.KAPRE_DEATH; }
    @Override protected int getStunFrames() { return 0; }
    @Override protected double hpDropChance() { return 1.0; }
    @Override protected double manaDropChance() { return 1.0; }
    @Override protected double attackRange() { return 0; }          // his own moves choose when to attack
    @Override protected java.awt.Color getOutlineColor() { return vanished ? null : new Color(255, 40, 24); }
    @Override public Color getAuraColor() { return vanished ? null : hordeStarted ? new Color(255, 40, 30) : new Color(255, 120, 40); }
    @Override public double getAuraRadius() { return 70; }
    @Override protected float getSpriteAlpha() { return (float) fade; }
    @Override public Color getBloodColor() { return new Color(90, 40, 20); }

    public boolean isVanished() { return vanished; }
    public boolean isHordePhase() { return hordeActive; }
    public int getMinionsLeft() { minions.removeIf(m -> !m.isAlive()); return minions.size(); }

    /** While hidden the Kapre cannot be hurt or touched. */
    @Override public int getTouchDamage() { return vanished ? 0 : super.getTouchDamage(); }
    @Override
    public void hit(World world, DamageType type, int baseDamage, double fromX) {
        if (vanished) return;
        super.hit(world, type, baseDamage, fromX);
    }

    private boolean enraged() { return hordeStarted; }

    @Override
    protected void onAlerted(World w) {
        w.getParticles().text(getCenterX(), getY() - 10, "ROOOAR!", new Color(255, 90, 60));
        w.getParticles().ring(getCenterX(), getCenterY(), new Color(255, 120, 60), 70, 30);
        w.getParticles().ring(getCenterX(), getCenterY(), Color.WHITE, 40, 20);
        w.getParticles().smoke(getCenterX(), getY() + 6, 8, 16);
        w.shake(14);
        GameAudio.playAt(Cue.KAPRE_ROAR, getCenterX(), getCenterY());
    }

    // ------------------------------------------------------------------ brain
    @Override
    protected void behave(World w) {
        Player p = w.getPlayer();
        boolean near = distanceTo(p) < 300;
        announced = announced || near;
        markAware(w, announced);
        if (!announced) { applyPhysics(w.getLevel(), true); return; }
        if (landed > 0) landed--;

        // at half health: vanish and call the horde (once)
        if (!hordeStarted && getHealth() <= getMaxHealth() / 2 && getHealth() > 0) { startHorde(w, p); }

        if (hordeActive) { updateHorde(w, p); return; }
        if (move == Move.SMASH) runSmash(w, p);
        else if (move == Move.SMOKE) runSmoke(w, p);
        else if (move == Move.THROW) runThrow(w, p);
        else decide(w, p);

        if (!vanished) fade = Math.min(1.0, fade + 0.08); else fade = Math.max(0.0, fade - 0.08);
        if (onGround && airborne) { airborne = false; }
        airborne = !onGround;
    }

    private void decide(World w, Player p) {
        double dx = p.getCenterX() - getCenterX(), dist = Math.abs(dx);
        facingRight = dx > 0;
        if (specialCd > 0) specialCd--;
        if (sweepCd > 0) sweepCd--;
        if (sweepTimer > 0) {                                                   // a wide arm sweep when Bokbok is right next to him
            sweepTimer--;
            vx = 0;
            applyPhysics(w.getLevel(), true);
            if (sweepTimer == 8) {
                w.getParticles().slash(getCenterX() + (facingRight ? 18 : -18), getCenterY() + 6, facingRight, 40, new Color(255, 120, 60));
                w.getParticles().dust(getCenterX() + (facingRight ? 20 : -20), getY() + getHeight(), facingRight ? 1 : -1, 5);
                w.shake(8);
                double reach = 46, x0 = facingRight ? getCenterX() : getCenterX() - reach;
                if (p.getBounds().intersects(new java.awt.Rectangle((int) x0, (int) getY() + 10, (int) reach, getHeight() - 10)))
                    w.hurtPlayer(2, getCenterX(), 3.8, -3.4);
            }
            return;
        }
        if (dist < 44 && sweepCd == 0 && Math.abs(p.getCenterY() - getCenterY()) < 30) { sweepTimer = 15; sweepCd = 48; return; }
        if (specialCd == 0 || (dist < 50 && specialCd < 70)) {                  // close combat = smash
            Move pick = (lastSpecial == 1 || dist < 50) ? Move.SMASH : (rng.nextInt(100) < 50 ? Move.SMOKE : Move.SMASH);
            if (dist > 80 && lastSpecial != 3 && rng.nextInt(100) < 55) pick = Move.THROW;
            if (pick == Move.SMOKE && getMinionsLeft() > 4) pick = Move.SMASH;   // not too many minions at once
            start(pick);
            return;
        }
        chase(w, enraged() ? 1.25 : 0.82);
    }

    private void start(Move m) { move = m; moveTimer = 0; smashAir = false; }

    // ---- skill 1: Hulk smash --------------------------------------------------------------
    private void runSmash(World w, Player p) {
        moveTimer++;
        int windup = enraged() ? 16 : SMASH_WINDUP;
        if (moveTimer == 1) {
            facingRight = p.getCenterX() > getCenterX();
            smashTargetX = (int) p.getCenterX();
            smashesLeft = enraged() ? 3 : 2;
            w.getParticles().text(getCenterX(), getY() - 10, "SMASH!", new Color(255, 120, 50));
            GameAudio.playAt(Cue.KAPRE_RUMBLE, getCenterX(), getCenterY());
        }
        if (!smashAir) {
            vx = 0;
            if (moveTimer < windup) {                                           // arms up, the ground shakes
                if (moveTimer % 4 == 0) { w.getParticles().dust(getCenterX(), getY() + getHeight(), 1, 2); w.getParticles().dust(getCenterX(), getY() + getHeight(), -1, 2); w.shake(3); }
                applyPhysics(w.getLevel(), true);
                return;
            }
            if (moveTimer == windup) {                                          // LEAP
                vy = -6.6;
                double air = 2 * 6.6 / 0.25;
                vx = Math.max(-3.2, Math.min(3.2, (smashTargetX - getCenterX()) / air));
                facingRight = vx >= 0;
                smashAir = true;
                w.getParticles().ring(getCenterX(), getY() + getHeight(), new Color(230, 160, 90), 50, 20);
                w.getParticles().smoke(getCenterX(), getY() + getHeight() - 2, 5, 18);
            }
        }
        if (smashAir) {
            applyPhysics(w.getLevel(), true);
            if (onGround && moveTimer > windup + 6) {                           // IMPACT
                smash(w, p);
                smashAir = false;
                landed = 16;
                if (--smashesLeft > 0) { smashTargetX = (int) p.getCenterX(); moveTimer = windup - 6; vx = 0; }
                else { moveTimer = 0; move = Move.NONE; lastSpecial = 1; specialCd = enraged() ? 50 : 100; }
            }
        }
    }

    private void smash(World w, Player p) {
        double fx = getCenterX(), fy = getY() + getHeight();
        w.getParticles().ring(fx, fy, new Color(255, 200, 120), 90, 30);
        w.getParticles().ring(fx, fy, Color.WHITE, 56, 20);
        w.getParticles().ring(fx, fy, new Color(255, 90, 40), 120, 38);
        w.getParticles().burst(fx, fy - 4, new Color(150, 96, 60), 46, 3.4);
        w.getParticles().burst(fx, fy - 4, new Color(255, 170, 70), 24, 2.8);
        w.getParticles().dust(fx - 12, fy, -1, 8);
        w.getParticles().dust(fx + 12, fy, 1, 8);
        w.getParticles().smoke(fx, fy - 2, 6, 40);
        w.getParticles().glow(fx, fy - 6, new Color(255, 150, 60), 60, 14);
        w.getParticles().fx("dust", fx, fy - 10, 4.5);
        w.getParticles().fx("hitBurst", fx, fy - 8, 3.0);
        w.shake(22);
        GameAudio.playAt(Cue.KAPRE_SMASH, fx, fy);
        boolean grounded = p.isOnGround() || p.getY() + p.getHeight() > fy - 6;
        if (grounded && Math.abs(p.getCenterX() - fx) < 70 && Math.abs(p.getCenterY() - getCenterY()) < 40) {      // the crushing blast
            if (w.hurtPlayer(3, fx, 4.4, -4.2)) w.getParticles().text(p.getCenterX(), p.getY() - 12, "CRUSHED!", new Color(255, 120, 60));
        }
        w.addHazard(new SoilWave(fx + 10, fy - 13, 1, 2.9, 2, 90));              // two shockwaves race away across the floor, faster and farther
        w.addHazard(new SoilWave(fx - 32, fy - 13, -1, 2.9, 2, 90));
        if (enraged()) { w.addHazard(new SoilWave(fx + 40, fy - 13, 1, 2.2, 2, 90)); w.addHazard(new SoilWave(fx - 62, fy - 13, -1, 2.2, 2, 90)); }     // a second pair, slower, to catch a jump made too early
    }

    // ---- skill 0: rock throw ----------------------------------------------------------------
    private void runThrow(World w, Player p) {
        moveTimer++;
        vx = 0;
        CreatureSheet.Clip ac = getCreature().clip("attack");
        if (moveTimer == 1) { facingRight = p.getCenterX() > getCenterX(); w.getParticles().text(getCenterX(), getY() - 10, "ROCK!", new Color(220, 200, 170)); }
        if (ac.isHitTick(moveTimer)) {                                          // the boulder leaves his hands
            double dir = facingRight ? 1 : -1, bx = getCenterX() + dir * 16, by = getY() + 4;
            double dist = Math.abs(p.getCenterX() - bx);
            w.addHazard(new Boulder(bx - 7, by, dir * Math.max(1.7, Math.min(3.4, dist / 62.0)), -3.1, 2));
            if (enraged()) w.addHazard(new Boulder(bx - 7, by - 6, dir * Math.max(1.2, Math.min(2.6, dist / 80.0)), -4.2, 3));     // enraged: a second, lobbed boulder
            w.getParticles().ring(bx, by + 6, new Color(220, 200, 170), 28, 16);
            w.shake(6);
            GameAudio.playAt(Cue.DASH, bx, by);
        }
        applyPhysics(w.getLevel(), true);
        if (moveTimer >= Math.round(ac.getTotalMs() * 60f / 1000f) + 6) {
            move = Move.NONE;
            lastSpecial = 3;
            specialCd = enraged() ? 45 : 80;
        }
    }

    // ---- skill 2: smoke, vanish and summon -------------------------------------------------
    private void runSmoke(World w, Player p) {
        moveTimer++;
        int windup = enraged() ? 22 : SMOKE_WINDUP;
        vx = 0;
        if (!vanished) {
            facingRight = p.getCenterX() > getCenterX();
            if (moveTimer == 1) { w.getParticles().text(getCenterX(), getY() - 10, "HUUUUFF...", new Color(190, 190, 200)); GameAudio.playAt(Cue.SMOKE_PUFF, getCenterX(), getCenterY()); }
            double hx = getCenterX() + (facingRight ? 14 : -14), hy = getY() + 10;       // cigar smoke gathers at the mouth
            if (moveTimer % 2 == 0) w.getParticles().smoke(hx, hy, 1 + moveTimer / 12, 8);
            if (moveTimer == windup) {                                               // the big breath: sight blocked + vanish
                w.startSmoke(SMOKE_FRAMES);
                w.getParticles().smoke(getCenterX(), getCenterY(), 22, 50);
                w.getParticles().fx("spiritSmoke", getCenterX(), getCenterY(), 5.0);
                w.getParticles().ring(getCenterX(), getCenterY(), new Color(150, 150, 160), 80, 30);
                w.shake(10);
                vanished = true;
                summon(w, p, 4, false);
            }
        } else if (moveTimer >= windup + SMOKE_FRAMES) {                            // the smoke thins: he comes back
            reappear(w, p, false);
            move = Move.NONE;
            lastSpecial = 2;
            specialCd = enraged() ? 100 : 160;
        }
        applyPhysics(w.getLevel(), true);
        fade = vanished ? Math.max(0.0, fade - 0.08) : Math.min(1.0, fade + 0.08);
    }

    // ---- skill 3: the horde at half health ----------------------------------------------------
    private void startHorde(World w, Player p) {
        hordeStarted = true;
        hordeActive = true;
        vanished = true;
        move = Move.NONE;
        hordeTimer = 0;
        vx = 0;
        w.startSmoke(SMOKE_FRAMES);
        w.getParticles().fx("spiritSmoke", getCenterX(), getCenterY(), 6.0);
        w.getParticles().text(getCenterX(), getY() - 12, "ENOUGH!", new Color(255, 80, 60));
        w.getParticles().smoke(getCenterX(), getCenterY(), 30, 60);
        w.getParticles().ring(getCenterX(), getCenterY(), new Color(255, 80, 50), 110, 36);
        w.getParticles().ring(getCenterX(), getCenterY(), Color.WHITE, 60, 24);
        w.shake(24);
        GameAudio.play(Cue.KAPRE_ROAR);
        GameAudio.play(Cue.SUMMON);
        summon(w, p, 12, true);
    }

    private void updateHorde(World w, Player p) {
        hordeTimer++;
        vx = 0;
        applyPhysics(w.getLevel(), true);
        fade = Math.max(0.0, fade - 0.08);
        minions.removeIf(m -> !m.isAlive());
        if (hordeTimer == 120) w.getParticles().text(p.getCenterX(), p.getY() - 20, "Defeat the horde!", new Color(255, 190, 120));
        if (minions.isEmpty() || hordeTimer > HORDE_TIMEOUT) {
            hordeActive = false;
            reappear(w, p, true);
            specialCd = 35;
        }
    }

    // ---- shared helpers -------------------------------------------------------------------
    private void reappear(World w, Player p, boolean angry) {
        Level lv = w.getLevel();
        double side = p.getCenterX() > lv.getWidthPx() / 2.0 ? -1 : 1;                 // appears on the far side from Bokbok
        double nx = Math.max(40, Math.min(lv.getWidthPx() - 40 - getWidth(), p.getCenterX() + side * (110 + rng.nextInt(50)) - getWidth() / 2.0));
        setX(nx);
        setY(lv.getHeightPx() - Level.TILE - getHeight());
        vy = 0;
        vanished = false;
        fade = 0.3;
        w.getParticles().smoke(getCenterX(), getCenterY(), 22, 40);
        w.getParticles().fx("spiritSmoke", getCenterX(), getCenterY(), 4.5);
        w.getParticles().ring(getCenterX(), getCenterY(), new Color(255, 120, 60), 90, 32);
        w.getParticles().text(getCenterX(), getY() - 10, angry ? "I AM THE FOREST!" : "ROOOAR!", new Color(255, 90, 60));
        w.shake(angry ? 20 : 12);
        GameAudio.playAt(Cue.KAPRE_ROAR, getCenterX(), getCenterY());
    }

    /** Calls aswang, tiktik and manananggal out of the smoke (the horde also adds a ghost). */
    private void summon(World w, Player p, int count, boolean horde) {
        Level lv = w.getLevel();
        char[] kinds = horde ? new char[] { 'A', 'X', 'M', 'A', 'X', 'M', 'A', 'G', 'X', 'M', 'G', 'A' } : new char[] { 'A', 'X', 'M' };
        double minX = 40, maxX = lv.getWidthPx() - 56;
        for (int i = 0; i < count; i++) {
            Enemy e = EnemyFactory.create(kinds[i % kinds.length], 0, 0);
            if (e == null) continue;
            double x = minX + (maxX - minX) * ((i + 0.5) / count) + (rng.nextDouble() - 0.5) * 24;
            if (Math.abs(x - p.getCenterX()) < 36) x += x < p.getCenterX() ? -40 : 40;      // never right on top of Bokbok
            x = Math.max(minX, Math.min(maxX, x));
            boolean flies = e instanceof Manananggal || e instanceof Ghost;
            e.setX(x);
            e.setY(flies ? 40 + rng.nextInt(30) : lv.getHeightPx() - Level.TILE - e.getHeight());
            w.spawnEnemy(e);
            minions.add(e);
            w.getParticles().smoke(e.getCenterX(), e.getCenterY(), 6, 14);
            w.getParticles().ring(e.getCenterX(), e.getCenterY(), new Color(210, 60, 60), 26, 18);
            w.getParticles().burst(e.getCenterX(), e.getCenterY(), new Color(255, 90, 60), 10, 1.6);
        }
    }

    // ------------------------------------------------------------------ looks
    @Override
    public void draw(Graphics2D g, int camX) {
        if (fade < 0.03) return;                                               // hidden in the smoke
        CreatureSheet cs = getCreature();
        int t = getAnimTick(), frame;
        CreatureSheet.Clip atk = cs.clip("attack"), hurt = cs.clip("hurt");
        int windup = enraged() ? 22 : SMASH_WINDUP;
        if (isHurt() && move == Move.NONE && sweepTimer == 0) frame = hurt.start + (t / 4) % hurt.count;
        else if (move == Move.SMASH && !smashAir) frame = atk.start + Math.min(3, moveTimer * 4 / windup);   // bends, lifts the boulder overhead
        else if (move == Move.SMASH) frame = atk.start + 3;                                                  // boulder overhead while flying
        else if (landed > 0) frame = POSE_SLAM;                                                              // fists slam the ground
        else if (move == Move.THROW) frame = atk.frameAt(moveTimer);
        else if (sweepTimer > 0) frame = POSE_SWEEP;
        else if (move == Move.SMOKE) frame = cs.clip("idle").frameAt(t / 2);                                 // heaving breaths
        else if (!onGround) frame = POSE_KICK;
        else if (Math.abs(vx) > 0.1) frame = cs.clip("walk").frameAt(enraged() ? (int) (t * 1.6) : t);
        else frame = cs.clip("idle").frameAt(t);
        if (move == Move.SMASH && !smashAir && moveTimer < windup && !isHurt()) {              // trembling with rage
            double sh = (t / 2) % 2 == 0 ? 0.6 : -0.6;
            g.translate(sh, 0);
            drawSprite(g, camX, cs.getSprite(), frame, true);
            g.translate(-sh, 0);
            return;
        }
        drawSprite(g, camX, cs.getSprite(), frame, true);
    }
}

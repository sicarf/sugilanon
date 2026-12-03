package sugilanon.enemy;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.entity.*;
import sugilanon.player.*;
import sugilanon.art.*;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * INHERITANCE + POLYMORPHISM:
 * Every mythical creature extends Enemy. update() is final (template method) -
 * children only define behave() and getWeakness().
 * Enemies drop XP orbs and sometimes potions when they die.
 */
public abstract class Enemy extends Entity {
    private final String name;
    private final int touchDamage;
    private final int xpValue;
    private int flash, stun, alert, animTick;
    private boolean wasAware, attackPose;
    private double knockVx;

    private final double sizeScale;
    private double artScale;                  // how much bigger than a 64x64 picture the monster is drawn
    private double footPad;                   // empty rows under the creature's feet in its picture (game units)
    private CreatureSheet creature;           // the new animated sprite sheet (null = use the old pictures)
    private String moveClipName = "walk";
    private int attackTick;
    private double lastX, lastY;
    private static final Cue[] NO_CUES = new Cue[0];
    private int idleWait = 60 + (int) (Math.random() * 240);          // frames until its next noise
    private int shownFrame = -1, smearFrame = -1, smearAge = 99;      // the picture before this one, fading out (motion blur)
    private boolean moving;

    protected Enemy(String name, double x, double y, int w, int h, int hp, int touchDamage, int xpValue) {
        this(name, x, y, w, h, hp, touchDamage, xpValue, GameConfig.ENEMY_SCALE);
    }

    /** sizeScale: how much bigger the picture AND the hit-box are. Bosses pass 1.0 (their pictures are already huge). */
    protected Enemy(String name, double x, double y, int w, int h, int hp, int touchDamage, int xpValue, double sizeScale) {
        super(x, y, (int) Math.round(w * sizeScale), (int) Math.round(h * sizeScale), Math.max(1, (int) Math.round(hp * GameConfig.ENEMY_HP_MULTIPLIER)));
        this.sizeScale = sizeScale;
        this.artScale = sizeScale;
        this.name = name;
        this.touchDamage = touchDamage > 0 ? touchDamage + GameConfig.ENEMY_TOUCH_BONUS : 0;
        this.xpValue = Math.max(1, (int) Math.round(xpValue * GameConfig.XP_MULTIPLIER));
    }

    /** Damage multiplier: 2.0 = very weak to it, 0.5 = resists it. */
    public abstract double getWeakness(DamageType type);

    protected abstract void behave(World world);

    protected boolean usesGravity() { return true; }
    protected int getStunFrames() { return 10; }
    protected double hpDropChance() { return GameConfig.HP_DROP_CHANCE; }
    protected double manaDropChance() { return GameConfig.MANA_DROP_CHANCE; }
    public boolean isBoss() { return false; }

    /** Big, tough monsters survive the Blade Slam (they are only hurt). */
    public boolean isStrong() { return isBoss() || getMaxHealth() >= Math.round(6 * GameConfig.ENEMY_HP_MULTIPLIER); }
    /** Colour of the splatter when this creature is hit or dies. */
    public Color getBloodColor() { return new Color(176, 24, 36); }

    @Override
    public final void update(World world) {
        animTick++;
        attackPose = distanceTo(world.getPlayer()) < attackRange();
        CreatureSheet.Clip ac = creature == null ? null : creature.clip("attack");
        boolean midSwing = ac != null && attackTick > 0 && attackTick % 70 < attackTicks(ac);
        if (attackPose || midSwing) {                    // plays from the start, once a second; a started swing is always finished
            attackTick++;
            if (attackTick % 70 == 1 && getAttackVoice() != null) GameAudio.playAt(getAttackVoice(), getCenterX(), getCenterY());      // the scream as the swing begins
            if (ac != null && ac.isHitTick(attackTick % 70)) onAttackContact(world);
        } else {
            attackTick = 0;
        }
        if (flash > 0) flash--;
        if (stun > 0) {
            stun--;
            vx = knockVx;
            if (usesGravity()) applyPhysics(world.getLevel(), true);
            else setX(getX() + vx);
            return;
        }
        double px = getX(), py = getY();
        behave(world);
        creatureSounds(world, px, py);
        if (!usesGravity() && !passesThroughWalls() && world.getLevel().collides(getX(), getY(), getWidth(), getHeight())) {
            setX(px); setY(py);                                              // flying monsters never get stuck inside rock
        }
    }

    /** Wing beats and heavy steps, only while the creature is near enough to be heard. */
    private void creatureSounds(World world, double px, double py) {
        Cue[] idle = getIdleCues();
        if (idle.length > 0 && --idleWait <= 0) {
            idleWait = 200 + (int) (Math.random() * 260);                       // every 3 to 8 seconds, while the hero is near enough to hear
            GameAudio.playAt(idle[(int) (Math.random() * idle.length)], getCenterX(), getCenterY(), 1.0);
        }
        if (getFlapPeriod() > 0 && animTick % getFlapPeriod() == 0) GameAudio.playAt(Cue.WING_FLAP, getCenterX(), getCenterY(), 0.8);
        Cue step = getStepCue();
        if (step != null && onGround && Math.abs(getX() - px) > 0.3 && animTick % 26 == 0) GameAudio.playAt(step, getCenterX(), getY() + getHeight(), 0.8);
    }

    private static int attackTicks(CreatureSheet.Clip clip) { return Math.round(clip.getTotalMs() * 60f / 1000f); }

    // ---- sound (each creature chooses its own voice; the timing is decided by the events above)
    /** The sound when this creature first notices the hero. */
    public Cue getAlertCue() { return Cue.WOLF_ALERT; }
    /** The sound at the moment its attack animation makes contact. */
    protected Cue getAttackCue() { return Cue.CLAW_SWIPE; }
    /** The noises it makes now and then while it lurks (one is picked at random). */
    protected Cue[] getIdleCues() { return NO_CUES; }
    /** The cry of pain when it is hit. */
    protected Cue getHurtCue() { return null; }
    /** The cry when it dies. */
    public Cue getDeathCue() { return null; }
    /** The scream at the START of its attack animation (before the claws land). */
    protected Cue getAttackVoice() { return null; }
    /** A heavy footstep while walking (null = silent feet). */
    protected Cue getStepCue() { return null; }
    /** Frames between wing beats of a flyer (0 = does not flap). */
    protected int getFlapPeriod() { return 0; }

    /** Only spirits (ghosts) may drift through walls. */
    protected boolean passesThroughWalls() { return false; }

    public void hit(World world, DamageType type, int baseDamage, double fromX) {
        int dmg = (int) Math.max(1, Math.round(baseDamage * getWeakness(type)));
        takeDamage(dmg);
        flash = 8;
        if (getHurtCue() != null && isAlive()) GameAudio.playAt(getHurtCue(), getCenterX(), getCenterY());
        stun = getStunFrames();
        knockVx = getCenterX() >= fromX ? 1.5 : -1.5;
        alert = 200;
        world.onEnemyHit(this, dmg, getWeakness(type));
    }

    /** What this enemy leaves behind. Bosses and dummies override the chances. */
    public List<Pickup> rollDrops(Random rng) {
        List<Pickup> drops = new ArrayList<>();
        int orbs = Math.max(1, xpValue / 5);
        for (int i = 0; i < orbs; i++) drops.add(new XpOrb(getCenterX() - 2.5, getCenterY() - 2.5, 5));
        if (rng.nextDouble() < hpDropChance()) drops.add(new HpPotionPickup(getCenterX() - 3, getCenterY() - 4));
        if (rng.nextDouble() < manaDropChance()) drops.add(new ManaPotionPickup(getCenterX() - 3, getCenterY() - 4));
        return drops;
    }

    protected int getAnimTick() { return animTick; }

    // ---- looks and scare effects (these never change how the game plays)
    protected boolean isHurt() { return flash > 0; }
    protected boolean isAttackPose() { return attackPose; }
    /** How close Bokbok must be before the monster shows its attack pose. */
    protected double attackRange() { return Math.max(20, getWidth() * 1.3 + 6); }
    /** Colour of the eerie glow around this monster (null = no glow). */
    public Color getAuraColor() { return null; }
    public double getAuraRadius() { return 22; }
    protected float getSpriteAlpha() { return 1f; }
    /** The picture left behind when this monster dies (null = nothing). */
    public Corpse makeCorpse() { return creature != null ? creatureCorpse(deathMode()) : makeLegacyCorpse(); }
    protected Corpse makeLegacyCorpse() { return null; }
    /** How the body behaves while the death animation plays. */
    protected Corpse.Mode deathMode() { return Corpse.Mode.STAY; }

    /** Called once when the monster first notices Bokbok: a red "!", a ring and a growl. */
    protected void onAlerted(World w) {
        w.getParticles().text(getCenterX(), getY() - 6, "!", new Color(255, 60, 50));
        w.getParticles().ring(getCenterX(), getCenterY(), new Color(255, 70, 60), 14, 14);
        GameAudio.playAt(getAlertCue(), getCenterX(), getCenterY());
    }

    protected void markAware(World w, boolean now) {
        if (now && !wasAware) onAlerted(w);
        wasAware = now;
    }

    /** Top-left corner of a picture of this monster, in world coordinates. */
    protected double[] spriteOrigin(Sprite s, boolean standOnGround) {
        double sw = s.getWidthUnits() * artScale, sh = s.getHeightUnits() * artScale;
        double dx = getX() + (getWidth() - sw) / 2.0;
        double dy = standOnGround ? getY() + getHeight() - sh + footPad * artScale : getY() + (getHeight() - sh) / 2.0;
        return new double[] { dx, dy };
    }

    /**
     * Draws a picture on this enemy. The picture may be bigger than the hit-box:
     * it is centred sideways, and either stands on the bottom (walkers) or is centred (flyers).
     */
    protected void drawSprite(Graphics2D g, int camX, Sprite s, int frame, boolean standOnGround) {
        double[] o = spriteOrigin(s, standOnGround);
        float alpha = getSpriteAlpha();
        Object oldHint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        if (artScale != 1.0) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);   // smooth the bigger size
        Composite old = g.getComposite();
        Color outline = getOutlineColor();
        if (outline != null && flash <= 0) {                                    // glowing, pulsing outline (the scary red halo)
            Sprite sil = s.silhouette(outline.getRGB() & 0xFFFFFF);
            float pulse = (float) (0.28 + 0.16 * Math.sin(animTick * 0.12 + getX()));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, pulse * alpha)));
            double d = 0.7 * artScale;
            sil.draw(g, o[0] - camX - d, o[1], frame, facingRight, false, artScale);
            sil.draw(g, o[0] - camX + d, o[1], frame, facingRight, false, artScale);
            sil.draw(g, o[0] - camX, o[1] - d, frame, facingRight, false, artScale);
        }
        drawSmear(g, camX, s, o, frame, alpha, old);
        g.setComposite(alpha < 0.99f ? AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha) : old);
        s.draw(g, o[0] - camX, o[1], frame, facingRight, flash > 0, artScale);
        g.setComposite(old);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint != null ? oldHint : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    /** When an attack picture changes, the previous one lingers for a few frames behind it, so the pictures flow into each other. */
    private void drawSmear(Graphics2D g, int camX, Sprite s, double[] o, int frame, float alpha, Composite old) {
        CreatureSheet.Clip attack = creature == null || s != creature.getSprite() ? null : creature.clip("attack");
        if (attack == null) return;
        if (frame != shownFrame) {
            boolean swinging = inClip(attack, frame) || inClip(attack, shownFrame);
            smearFrame = swinging ? shownFrame : -1;
            shownFrame = frame;
            smearAge = 0;
        }
        if (smearFrame >= 0 && smearAge < 6) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha * 0.55f * (1 - smearAge / 6f)));
            s.draw(g, o[0] - camX - (facingRight ? 1.2 : -1.2), o[1], smearFrame, facingRight, false, artScale);
            g.setComposite(old);
        }
        smearAge++;
    }

    private static boolean inClip(CreatureSheet.Clip c, int frame) { return frame >= c.start && frame < c.start + c.count; }

    /** Colour of the glowing outline drawn around the monster (null = none). By default it is the colour of its aura. */
    protected Color getOutlineColor() { return getAuraColor(); }
    /** How much bigger than its picture's normal size this monster is drawn. */
    public double getSpriteScale() { return artScale; }

    // ---------------------------------------------------------------- animated creature sheets
    /**
     * Uses the animated sprite sheet called sheetName ("Aswang" ...). moveClip = the clip played while moving ("walk", "fly", "float").
     * art = how many times bigger than 64x64 the picture is drawn. If the sheet is missing the old pictures are used.
     */
    protected void useSheet(String sheetName, String moveClip, double art) { useSheet(sheetName, moveClip, art, 1); }

    /** pixelScale 2 or 3 = a giant boss: the pictures are enlarged and smoothed once (Scale2x / Scale3x). */
    protected void useSheet(String sheetName, String moveClip, double art, int pixelScale) {
        creature = CreatureSheet.get(sheetName, pixelScale);
        moveClipName = moveClip;
        if (creature != null) {
            artScale = art;
            footPad = creature.isCentered() ? 0 : creature.getFootPadUnits();
        }
    }

    /** Called on the frame the attack animation touches: a claw swipe in front of the monster. */
    protected void onAttackContact(World w) {
        double dir = facingRight ? 1 : -1;
        w.getParticles().slash(getCenterX() + dir * getWidth() * 0.5, getCenterY(), facingRight, getWidth() * 0.9, new Color(255, 120, 100));
        GameAudio.playAt(getAttackCue(), getCenterX(), getCenterY());
    }

    /** Which clip is playing: hurt, attack, move or idle. Subclasses may force "moving" (a pounce, a dive). */
    protected boolean isMovingNow() { return moving; }

    @Override
    public void draw(Graphics2D g, int camX) {
        if (creature == null) { drawLegacy(g, camX); return; }
        moving = Math.abs(getX() - lastX) + Math.abs(getY() - lastY) > 0.12;
        lastX = getX(); lastY = getY();
        CreatureSheet.Clip clip;
        int frame;
        CreatureSheet.Clip attack = creature.clip("attack");
        if (isHurt() && creature.clip("hurt") != null) {
            clip = creature.clip("hurt");
            frame = clip.start + Math.min(clip.count - 1, (8 - flash) * clip.count / 8);
        } else if (attackTick > 0 && attack != null && attackTick % 70 < attackTicks(attack)) {
            frame = attack.frameAt(attackTick % 70);
            drawStriking(g, camX, attack, attackTick % 70, frame);
            return;
        } else if (isMovingNow() && creature.clip(moveClipName) != null) {
            frame = creature.clip(moveClipName).frameAt((int) (animTick * 1.4));
        } else {
            frame = creature.clip("idle").frameAt(animTick);
        }
        drawSprite(g, camX, creature.getSprite(), frame, !creature.isCentered());
    }

    /**
     * Attack with body motion on every frame: pull back and crouch, spring forward at the moment of contact, settle back.
     * Only the picture moves; the hit-box stays where it is.
     */
    private void drawStriking(Graphics2D g, int camX, CreatureSheet.Clip clip, int t, int frame) {
        int length = attackTicks(clip), hit = 0;
        while (hit < length && !clip.isHitTick(hit)) hit++;
        if (hit >= length) hit = length / 2;
        int windEnd = Math.max(1, hit - 6), strikeEnd = Math.min(length - 1, hit + 3);
        double lean, stretch;                                       // lean: game units forward; stretch: >0 long and low, <0 short and tall
        if (t < windEnd) {
            double k = ease(t / (double) windEnd);
            lean = -3.0 * k;
            stretch = -0.06 * k;
        } else if (t < strikeEnd) {
            double k = 1 - Math.pow(1 - (t - windEnd) / (double) (strikeEnd - windEnd), 3);
            lean = -3.0 + 8.0 * k;
            stretch = -0.06 + 0.15 * k;
        } else {
            double k = ease((t - strikeEnd) / (double) Math.max(1, length - strikeEnd));
            lean = 5.0 * (1 - k);
            stretch = 0.09 * (1 - k);
        }
        Graphics2D body = (Graphics2D) g.create();
        double footX = getCenterX() - camX, footY = getY() + getHeight();
        body.translate(footX + (facingRight ? lean : -lean), footY);
        body.scale(1 + stretch, 1 - stretch * 0.7);
        body.translate(-footX, -footY);
        drawSprite(body, camX, creature.getSprite(), frame, !creature.isCentered());
        body.dispose();
    }

    private static double ease(double k) { k = Math.max(0, Math.min(1, k)); return k * k * (3 - 2 * k); }

    /** The old picture of this monster (used only if its sprite sheet is missing). */
    protected void drawLegacy(Graphics2D g, int camX) { }

    /** Death animation from the sprite sheet (the dissolve is part of the clip). */
    protected Corpse creatureCorpse(Corpse.Mode mode) {
        CreatureSheet.Clip death = creature.clip("death");
        double[] o = spriteOrigin(creature.getSprite(), !creature.isCentered());
        return new Corpse(creature.getSprite(), death.frames(), o[0], o[1], facingRight, mode);
    }

    protected boolean hasSheet() { return creature != null; }
    protected CreatureSheet getCreature() { return creature; }
    protected int getAttackTick() { return attackTick; }

    public String getName() { return name; }
    public int getTouchDamage() { return touchDamage; }
    public int getXpValue() { return xpValue; }

    protected Color tint(Color c) { return flash > 0 ? Color.WHITE : c; }

    protected static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }

    /**
     * Notices Bokbok if he is close AND visible (Bresenham line of sight).
     * After noticing him, the enemy stays alert for a while, even behind a small wall.
     */
    private boolean hunting;
    /** The last monsters of an area go looking for Bokbok, wherever he is (so nobody stays lost in a far corner). */
    public void setHunting(boolean on) { hunting = on; }
    /** A sight range, or "everywhere" when this monster is hunting. */
    protected double range(double r) { return hunting ? 1e9 : r; }

    protected boolean aware(World w, double range) {
        range = range(range);
        Player p = w.getPlayer();
        if (distanceTo(p) < range
                && w.getLevel().hasLineOfSight(getCenterX(), getCenterY(), p.getCenterX(), p.getCenterY())) {
            alert = 150;
        } else if (alert > 0) {
            alert--;
        }
        markAware(w, alert > 0);
        return alert > 0;
    }

    protected void chase(World w, double speed) {
        double dir = w.getPlayer().getCenterX() > getCenterX() ? 1 : -1;
        vx = dir * speed;
        facingRight = dir > 0;
        applyPhysics(w.getLevel(), true);
        if (hitWall && onGround) vy = -4.2;           // hop over obstacles
        else if (onGround && edgeAhead(w.getLevel())) vy = -4.6;   // leap across a pit instead of walking into it
    }

    /** True when there is no ground just ahead (the edge of a platform or a pit). */
    protected boolean edgeAhead(Level level) {
        double x = facingRight ? getX() + getWidth() + 1 : getX() - 5;
        return !level.collides(x, getY() + getHeight() + 1, 4, 4);
    }

    protected void patrol(World w, double speed) {
        vx = facingRight ? speed : -speed;
        applyPhysics(w.getLevel(), true);
        if (hitWall || (onGround && edgeAhead(w.getLevel()))) facingRight = !facingRight;     // turn around at a ledge or pit
    }

    /** Small health bar above a wounded enemy (bosses use the big bar in the HUD). */
    public void drawOverlay(Graphics2D g, int camX) {
        if (isBoss() || getHealth() >= getMaxHealth()) return;
        int bw = Math.max(10, getWidth());
        int x = (int) getX() - camX + (getWidth() - bw) / 2, y = (int) getY() - 5;
        g.setColor(new Color(40, 0, 0));
        g.fillRect(x, y, bw, 2);
        g.setColor(new Color(230, 50, 50));
        g.fillRect(x, y, bw * getHealth() / getMaxHealth(), 2);
    }
}

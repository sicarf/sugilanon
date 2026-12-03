package sugilanon.player;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.entity.*;
import sugilanon.enemy.*;
import sugilanon.art.*;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * BOKBOK: an innocent teenage boy who did not believe in mythical creatures... until tonight.
 * Smooth controls: acceleration, coyote time, jump buffering, variable jump height and a dash.
 */
public class Player extends Entity {
    public static final int MAX_POTIONS = GameConfig.MAX_POTIONS;
    private static final double SPEED = GameConfig.PLAYER_SPEED, JUMP = -GameConfig.PLAYER_JUMP;

    private final Inventory inventory = new Inventory();
    private final List<Skill> skills = new ArrayList<>();
    private final Stats stats = new Stats();

    private double mana;
    private int maxMana = GameConfig.PLAYER_MAX_MANA;
    private int xp, level = 1;
    private int hpPotions, manaPotions, powerBonus;
    private boolean levelUpPending;
    private final ArrayDeque<double[]> trail = new ArrayDeque<>();   // dash after-images
    private int idleTick;
    private int outfitTier;          // 0-5: the hero's outfit grows with every level

    private int invuln, slash, knock, anim, dash, dashCd, coyote, jumpBuf, dashDir;
    private int airTick, landTick, deathTick;      // animation helpers for the Bokbok sheet
    private double knockVx;
    private int slam, slamTime;      // Blade Slam: 0 = not slamming, 1 = rising, 2 = diving with the sword down
    private long drawTick;           // animates the sword's glow
    private int reversed;            // frames left of the Tikbalang's "Baliktad" curse (left/right keys swapped)

    public Player(double x, double y) {
        super(x, y, 10, 14, GameConfig.PLAYER_MAX_HP);
        inventory.add(new Tungkod());
        skills.add(new SlashWave());
        mana = maxMana;
    }

    // ------------------------------------------------------------ encapsulated state
    public Inventory getInventory() { return inventory; }
    public List<Skill> getSkills() { return skills; }
    public Stats getStats() { return stats; }
    public double getMana() { return mana; }
    public int getMaxMana() { return maxMana; }
    public int getXp() { return xp; }
    public int getLevel() { return level; }
    public int getHpPotions() { return hpPotions; }
    public int getManaPotions() { return manaPotions; }
    public int getPowerBonus() { return powerBonus - (curse == Curse.WEAK ? 1 : 0); }

    /** The dwende's punishment for wrong bugtong: SLOW (walks slower) or WEAK (hits softer). It lasts until the area is left. */
    public enum Curse { NONE, SLOW, WEAK }
    private Curse curse = Curse.NONE;
    public Curse getCurse() { return curse; }
    public void setCurse(Curse c) { curse = c == null ? Curse.NONE : c; }
    public int getOutfitTier() { return outfitTier; }
    public void setOutfitTier(int t) { outfitTier = Math.max(0, Math.min(5, t)); }

    public int getMeleeDamage() {
        Weapon w = inventory.get(DamageType.SWORD);
        return (w == null ? 1 : w.getDamage()) + powerBonus;
    }

    public void gainMana(double n) { mana = Math.min(maxMana, mana + n); }

    public boolean spendMana(int n) {
        if (mana < n) return false;
        mana -= n;
        return true;
    }

    public void addHpPotion() { hpPotions = Math.min(MAX_POTIONS, hpPotions + 1); }
    public void addManaPotion() { manaPotions = Math.min(MAX_POTIONS, manaPotions + 1); }

    public void gainXp(int n) {
        xp += n;
        int newLevel = XpTable.levelFor(xp);       // binary search
        while (level < newLevel) {
            level++;
            maxMana += 5;
            if (level % 2 == 0) increaseMaxHealth(1);
            setHealth(getMaxHealth());
            mana = maxMana;
            if (level >= 3 && !hasSkill(HolyBurst.class)) skills.add(new HolyBurst());
            levelUpPending = true;
        }
    }

    private boolean hasSkill(Class<? extends Skill> type) {
        for (Skill s : skills) if (type.isInstance(s)) return true;
        return false;
    }

    /** Adds a skill once (learning it again changes nothing). */
    public void learn(Skill skill) {
        if (!hasSkill(skill.getClass())) skills.add(skill);
    }

    public boolean hasPandaySword() { return inventory.get(DamageType.SWORD) instanceof PandaySword; }

    public void startSlam() {
        slam = 1;
        slamTime = 0;
        vy = -5.0;
        vx = 0;
        knock = 0;
        dash = 0;
    }

    public boolean isSlamming() { return slam > 0; }

    public boolean consumeLevelUp() {
        boolean r = levelUpPending;
        levelUpPending = false;
        return r;
    }

    public void applyAgimat(int hp, int manaBonus, int power) {
        if (hp > 0) increaseMaxHealth(hp);
        maxMana += manaBonus;
        mana = maxMana;
        powerBonus += power;
    }

    /** Brings back a saved game: experience, hearts, mana, potions and items. */
    public void restoreProgress(int xp, int maxHp, int hp, int maxMana, int hpPotions, int manaPotions, int powerBonus, boolean panday, int holyWater, int garlic) {
        this.xp = xp;
        this.level = XpTable.levelFor(xp);
        setMaxHealth(maxHp);
        setHealth(hp);
        this.maxMana = maxMana;
        this.mana = maxMana;
        this.hpPotions = Math.min(MAX_POTIONS, hpPotions);
        this.manaPotions = Math.min(MAX_POTIONS, manaPotions);
        this.powerBonus = powerBonus;
        if (level >= 3 && !hasSkill(HolyBurst.class)) skills.add(new HolyBurst());
        if (panday) new PandaySword().grantTo(this);
        if (holyWater >= 0) { HolyWater hw = new HolyWater(); hw.setAmmo(holyWater); inventory.add(hw); }
        if (garlic >= 0) { Garlic gl = new Garlic(); gl.setAmmo(garlic); inventory.add(gl); }
    }

    public void respawn(double x, double y) {
        setX(x); setY(y);
        vx = 0; vy = 0;
        setHealth(getMaxHealth());
        mana = maxMana;
        slam = 0; invuln = 60; knock = 0; slash = 0; dash = 0; dashCd = 0; reversed = 0;
    }

    // ------------------------------------------------------------ update
    @Override
    public void update(World world) {
        Input in = world.getInput();
        inventory.tick();
        for (Skill s : skills) s.tick();
        if (invuln > 0) invuln--;
        if (reversed > 0) {
            reversed--;
            if (reversed % 7 == 0) world.getParticles().sparkle(getCenterX() + (reversed % 14) - 7, getY() - 2, new Color(200, 110, 255));
            if (reversed == 0) world.getParticles().text(getCenterX(), getY() - 10, "Controls restored", new Color(160, 255, 190));
        }
        if (slash > 0) slash--;
        if (dashCd > 0) dashCd--;
        mana = Math.min(maxMana, mana + GameConfig.MANA_REGEN);

        if (onGround) coyote = 6; else if (coyote > 0) coyote--;
        if (onGround) airTick = 0; else airTick++;
        if (landTick > 0) landTick--;

        if (slam > 0) {                                  // Blade Slam: no steering until the sword hits the ground
            vx = 0;
            invuln = Math.max(invuln, 2);
            slamTime++;
            if (slam == 1 && vy >= -0.5) slam = 2;
            if (slam == 2) {
                vy = 6.0;
                world.getParticles().sparkle(getCenterX() + (slamTime % 5) - 2, getY(), new Color(130, 205, 255));
            }
            in.consume(KeyEvent.VK_J);
        } else if (knock > 0) {
            knock--;
            vx = knockVx;
        } else if (dash > 0) {
            dash--;
            vx = dashDir * 3.6;
            vy = 0;
            world.getParticles().burst(getCenterX(), getCenterY() + 2, new Color(200, 220, 255), 1, 0.4);
        } else {
            double target = 0;
            boolean left = in.isDown(KeyEvent.VK_A) || in.isDown(KeyEvent.VK_LEFT);
            boolean right = in.isDown(KeyEvent.VK_D) || in.isDown(KeyEvent.VK_RIGHT);
            if (reversed > 0) { boolean tmp = left; left = right; right = tmp; }          // cursed: the keys are swapped!
            double top = curse == Curse.SLOW ? SPEED * 0.6 : SPEED;
            if (left) { target = -top; facingRight = false; }
            if (right) { target = top; facingRight = true; }
            if (target != 0) {
                double accel = onGround ? 0.35 : 0.22;
                vx += clamp(target - vx, -accel, accel);
            } else {
                double fric = onGround ? 0.4 : 0.1;
                if (Math.abs(vx) <= fric) vx = 0; else vx -= Math.signum(vx) * fric;
            }

            boolean jumpPressed = in.consume(KeyEvent.VK_W) | in.consume(KeyEvent.VK_UP) | in.consume(KeyEvent.VK_SPACE);
            if (jumpPressed) jumpBuf = 6; else if (jumpBuf > 0) jumpBuf--;
            if (jumpBuf > 0 && coyote > 0) {
                vy = JUMP;
                jumpBuf = 0;
                coyote = 0;
                stats.add(StatType.JUMP);
                world.getParticles().dust(getCenterX(), getY() + getHeight(), 1, 3);
                world.getParticles().dust(getCenterX(), getY() + getHeight(), -1, 3);
                GameAudio.play(Cue.JUMP);
            }
            boolean held = in.isDown(KeyEvent.VK_W) || in.isDown(KeyEvent.VK_UP) || in.isDown(KeyEvent.VK_SPACE);
            if (!held && vy < -2.0) vy = -2.0;           // release early = short hop

            if (in.consume(KeyEvent.VK_SHIFT) && dashCd == 0) {
                dash = 9;
                GameAudio.play(Cue.DASH);
                dashCd = 40;
                dashDir = facingRight ? 1 : -1;
                stats.add(StatType.DASH);
                world.getParticles().fx("wind", getCenterX() - dashDir * 6, getCenterY() + 2, 1.5, !facingRight);       // the rush of wind behind the dash
            }

            if (in.consume(KeyEvent.VK_J)) useWeapon(DamageType.SWORD, world);
            if (in.consume(KeyEvent.VK_1) | in.consume(KeyEvent.VK_NUMPAD1)) useWeapon(DamageType.HOLY_WATER, world);
            if (in.consume(KeyEvent.VK_2) | in.consume(KeyEvent.VK_NUMPAD2)) useWeapon(DamageType.GARLIC, world);
            if (in.consume(KeyEvent.VK_U)) useSkill("U", world);
            if (in.consume(KeyEvent.VK_3) | in.consume(KeyEvent.VK_NUMPAD3)) useSkill("3", world);
            if (in.consume(KeyEvent.VK_4) | in.consume(KeyEvent.VK_NUMPAD4)) useSkill("4", world);
            if (in.consume(KeyEvent.VK_Z)) drinkHp(world);
            if (in.consume(KeyEvent.VK_X)) drinkMana(world);
            stats.addMoved(Math.abs(vx));
        }
        idleTick++;
        if (vx != 0 && onGround) anim++;
        boolean wasOnGround = onGround;
        double fallSpeed = vy;
        applyPhysics(world.getLevel(), dash <= 0);
        if (slam == 2 && onGround) slamImpact(world);
        else if (slam > 0 && slamTime > 150) slam = 0;          // (safety: never stay stuck in the air)

        // ---- visual effects only
        double feetY = getY() + getHeight();
        if (!wasOnGround && onGround && fallSpeed > 2.5) {                       // landing
            landTick = 6;
            GameAudio.play(Cue.LAND, Math.min(1.0, 0.5 + fallSpeed / 8));
            world.getParticles().fx("dust", getCenterX(), feetYFx(), 0.8);
            world.getParticles().dust(getCenterX(), feetY, 1, 4);
            world.getParticles().dust(getCenterX(), feetY, -1, 4);
            world.getParticles().ring(getCenterX(), feetY, new Color(210, 190, 150), 10, 12);
        }
        if (onGround && Math.abs(vx) > 0.6 && anim % 10 == 0 && dash <= 0) GameAudio.footstep(GameAudio.isStoneArea(world.getLevelNumber()));   // one step per stride
        if (onGround && Math.abs(vx) > 0.6 && anim % 9 == 0) {                   // footsteps
            world.getParticles().dust(getCenterX() - (facingRight ? 3 : -3), feetY, facingRight ? -1 : 1, 1);
        }
        if (dash > 0) trail.addLast(new double[] { getX(), getY(), facingRight ? 1 : 0 });
        else if (!trail.isEmpty()) trail.removeFirst();
        while (trail.size() > 7) trail.removeFirst();
    }

    private void useWeapon(DamageType type, World world) {
        Weapon w = inventory.get(type);
        if (w != null && w.use(world, this) && type == DamageType.SWORD) stats.add(StatType.ATTACK);
    }

    /** Skills are found by their key, so learning them in any order never mixes up the buttons. */
    private void useSkill(String key, World world) {
        for (Skill s : skills) {
            if (s.getKey().equals(key)) {
                if (s.cast(world, this)) stats.add(StatType.SKILL);
                return;
            }
        }
    }

    private void slamImpact(World world) {
        slam = 0;
        landTick = 10;
        double floor = getY() + getHeight();
        world.addProjectile(new Shockwave(getCenterX(), floor, powerBonus));
        world.getParticles().burst(getCenterX(), floor - 2, new Color(130, 205, 255), 36, 3.4);
        world.getParticles().ring(getCenterX(), floor, new Color(210, 240, 255), 44, 24);
        world.getParticles().fx("dust", getCenterX(), feetYFx(), 1.6);
        world.getParticles().fx("fire", getCenterX(), floor - 10, 3.2);                 // the blade slam ends in a burst of fire
        world.shake(18);
        GameAudio.play(Cue.SLAM_IMPACT);
    }

    private void drinkHp(World world) {
        if (hpPotions > 0 && getHealth() < getMaxHealth()) {
            hpPotions--;
            setHealth(getHealth() + GameConfig.HP_POTION_HEAL);
            stats.add(StatType.POTION);
            world.getParticles().text(getCenterX(), getY() - 6, "+" + GameConfig.HP_POTION_HEAL + " HP", new Color(255, 110, 120));
            world.getParticles().burst(getCenterX(), getCenterY(), new Color(255, 100, 110), 8, 1.0);
            world.getParticles().fx("magic", getCenterX(), feetYFx() - 6, 1.3);
            GameAudio.play(Cue.HEAL);
        }
    }

    private void drinkMana(World world) {
        if (manaPotions > 0 && mana < maxMana) {
            manaPotions--;
            gainMana(GameConfig.MANA_POTION_RESTORE);
            stats.add(StatType.POTION);
            world.getParticles().text(getCenterX(), getY() - 6, "+" + GameConfig.MANA_POTION_RESTORE + " MP", new Color(110, 160, 255));
            world.getParticles().burst(getCenterX(), getCenterY(), new Color(100, 150, 255), 8, 1.0);
            world.getParticles().fx("magic", getCenterX(), feetYFx() - 6, 1.3);
            GameAudio.play(Cue.MANA_DRINK);
        }
    }

    /** Returns true if Bokbok was really hurt (not invulnerable / dashing). */
    public boolean hurt(int dmg, double fromX) { return hurt(dmg, fromX, 1.8, -2.5); }

    /** Hurt with a custom knock-back speed and lift (the boss kick throws Bokbok far). */
    public boolean hurt(int dmg, double fromX, double knockSpeed, double lift) {
        if (GameConfig.GOD_MODE || invuln > 0 || dash > 0) return false;
        takeDamage(dmg);
        invuln = GameConfig.HURT_INVULN_FRAMES;
        knock = knockSpeed > 2.5 ? 11 : 8;
        knockVx = getCenterX() >= fromX ? knockSpeed : -knockSpeed;
        vy = lift;
        return true;
    }

    /** The Tikbalang's curse: left and right keys are swapped for this many frames. */
    public void reverseControls(int frames) { reversed = Math.max(reversed, frames); }
    public int getReversedFrames() { return reversed; }

    private double feetYFx() { return getY() + getHeight() - 3; }

    public void startSlash() { slash = HeroSheet.SWING_FRAMES; }

    /** Puts Bokbok back on safe ground after a fall (he keeps a moment of safety). */
    public void teleport(double x, double y) {
        setX(x); setY(y);
        vx = 0; vy = 0;
        knock = 0; dash = 0; slam = 0;
        invuln = 90;
    }

    @Override public int getDrawOrder() { return 8; }

    @Override
    public void draw(Graphics2D g, int camX) {
        Gender who = GameSettings.getGender();
        Sprite me = SpriteBank.player(who, outfitTier);
        HeroSheet sheet = SpriteBank.heroSheet(who);                        // null = the old painted hero
        double sc = sheet != null ? HeroSheet.GAME_SCALE : 1.0;
        double dx = getX() - camX + (getWidth() - me.getWidthUnits() * sc) / 2.0;
        double dy = sheet != null ? getY() + getHeight() - sheet.getFeetRow() / (double) Sprite.PX * sc
                                  : getY() + getHeight() - me.getHeightUnits() + 0.5;
        Object oldInterp = g.getRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION);
        if (sheet != null) g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);   // smooth the bigger size
        if (isAlive()) deathTick = 0; else deathTick++;
        if (onGround && isAlive()) {                                        // soft shadow under the feet
            g.setColor(new Color(0, 0, 0, 70));
            g.fill(new java.awt.geom.Ellipse2D.Double(getCenterX() - camX - 6, getY() + getHeight() - 1.4, 12, 2.8));
        }
        int trailPose = sheet != null ? sheet.getWalk() + 2 : 3;
        int n = 0;
        for (double[] t : trail) {                                          // dash after-images
            n++;
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.10f + 0.26f * n / (trail.size() + 1)));
            me.draw(g, t[0] - getX() + dx, t[1] - getY() + dy, trailPose, t[2] > 0, false, sc);
        }
        g.setComposite(AlphaComposite.SrcOver);
        if (isAlive() && invuln > 0 && (invuln / 4) % 2 == 0 && knock <= 0) { restoreInterp(g, oldInterp); return; }   // blink when hurt (the hurt pose itself always shows)
        int pose;
        if (sheet != null) {
            pose = sheet.pose(isAlive(), deathTick, knock, slash, onGround, airTick, vy, landTick, dash, vx, anim, idleTick);
        } else if (!onGround) pose = vy < 0 ? 6 : 7;                        // jump / fall
        else if (vx != 0) pose = 2 + (anim / 5) % 4;                        // walk cycle
        else pose = (idleTick / 28) % 2;                                    // breathing
        if (slam > 0 && sheet != null) pose = sheet.getAttack() + (slam == 1 ? 1 : 3);
        if (slash > 0 && slam == 0 && isAlive()) dx += (facingRight ? 1 : -1) * lunge(HeroSheet.SWING_FRAMES - slash);   // the body leans into the swing
        me.draw(g, dx, dy, pose, facingRight, false, sc);
        restoreInterp(g, oldInterp);
        if (sheet != null && isAlive() && hasPandaySword()) drawPandaySword(g, camX, sheet, pose, dx, dy, sc);
    }

    /** How far (game units) the body moves forward at frame t of a swing: a small step back, then a smooth thrust. */
    private static double lunge(int t) {
        if (t < 4) return -1.2 * Math.sin(Math.PI * t / 4.0);
        return 2.6 * Math.sin(Math.PI * (t - 4) / (double) (HeroSheet.SWING_FRAMES - 4));
    }

    /**
     * Hand position and blade angle at (fractional) frame t of a swing, as { x, y, angle } for a hero facing right, in picture pixels.
     * The sprite has only four attack pictures, so the sword is interpolated between their hand positions every game frame.
     */
    private static double[] swingPose(HeroSheet sheet, double t) {
        double[] times = { 0, 3.5, 7, 11, HeroSheet.SWING_FRAMES };
        int a = sheet.getAttack();
        int[] frames = { sheet.getIdle(), a + 1, a + 2, a + 3, sheet.getIdle() };
        double angle = 0, x = 0, y = 0, prevAngle = 0;
        for (int i = 0; i < times.length; i++) {
            int[] h = EspadaArt.handOf(sheet, frames[i]);
            double next = Math.atan2(h[3] - h[1], h[2] - h[0]);
            if (i > 0) while (next < prevAngle) next += Math.PI * 2;                  // always turn the same way: back, over the head, forward, down
            int[] last = EspadaArt.handOf(sheet, frames[Math.max(0, i - 1)]);
            if (i > 0 && t <= times[i]) {
                double k = Math.max(0, (t - times[i - 1]) / (times[i] - times[i - 1]));
                if (i == 1 || i == times.length - 1) k = k * k * (3 - 2 * k);        // ease in at the start and out at the end
                x = last[0] + (h[0] - last[0]) * k;
                y = last[1] + (h[1] - last[1]) * k;
                angle = prevAngle + (next - prevAngle) * k;
                return new double[] { x, y, angle };
            }
            prevAngle = next;
            x = h[0];
            y = h[1];
        }
        return new double[] { x, y, prevAngle };
    }

    /** The Espada in the hero's hand, burning blue. It follows the hand of every animation picture. */
    private void drawPandaySword(Graphics2D g, int camX, HeroSheet sheet, int pose, double dx, double dy, double sc) {
        drawTick++;
        double unit = sc / Sprite.PX;                                         // game units per picture pixel
        final double length = 15;
        double side = facingRight ? 1 : -1;
        if (slash > 0 && slam == 0) {
            int t = HeroSheet.SWING_FRAMES - slash;
            java.awt.Composite keep = g.getComposite();
            for (int ghost = 3; ghost >= 0; ghost--) {                        // faint copies behind the blade = motion blur
                double when = t - ghost * 0.8;
                if (ghost > 0 && (when < 2 || t > 12)) continue;
                double[] p = swingPose(sheet, when);
                double gx = dx + (facingRight ? p[0] : HeroSheet.SIZE - p[0]) * unit, gy = dy + p[1] * unit;
                double angle = facingRight ? p[2] : Math.PI - p[2];
                if (ghost > 0) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.34f - ghost * 0.08f));
                else g.setComposite(keep);
                EspadaArt.draw(g, gx, gy, angle, length, ghost > 0 ? 0 : 1.0, drawTick);
            }
            g.setComposite(keep);
            return;
        }
        int[] h = EspadaArt.handOf(sheet, pose);
        double gx = dx + (facingRight ? h[0] : HeroSheet.SIZE - h[0]) * unit, gy = dy + h[1] * unit;
        double angle = Math.atan2(h[3] - h[1], (h[2] - h[0]) * side);
        double power = 0.8;
        if (slam == 1) { angle = -Math.PI / 2; gx = getCenterX() - camX + side * 3; gy = getY() - 1; power = 1; }          // raised high
        else if (slam == 2) { angle = Math.PI / 2; gx = getCenterX() - camX + side * 4; gy = getY() + 3; power = 1; }      // driven down
        double floor = getY() + getHeight() - 0.8;
        if (slam == 0 && onGround && gy + Math.sin(angle) * length > floor) {          // rest the tip on the ground, not under it
            double lift = Math.asin(Math.max(0, Math.min(1, (floor - gy) / length)));
            angle = Math.cos(angle) >= 0 ? lift : Math.PI - lift;
        }
        EspadaArt.draw(g, gx, gy, angle, length, power, drawTick);
    }

    private static void restoreInterp(Graphics2D g, Object old) {
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, old != null ? old : java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}

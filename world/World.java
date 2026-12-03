package sugilanon.world;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.scenery.*;
import sugilanon.entity.*;
import sugilanon.enemy.*;
import sugilanon.player.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Holds everything in the current level and updates it each frame. */
@SuppressWarnings("this-escape")
public class World {
    public static final int VIEW_W = 320, VIEW_H = 180;

    private final Input input;
    private final Player player = new Player(0, 0);
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<Pickup> pickups = new ArrayList<>();
    private final List<Corpse> corpses = new ArrayList<>();
    private final List<Enemy> pendingEnemies = new ArrayList<>();     // spawned during the update (added after the loop)
    private int smoke;                                                 // frames of the Kapre's blinding smoke left
    /** Moments of a boss fight when the boss and the hero talk (the game pauses for the conversation). */
    public enum BossTalk { ENCOUNTER, DEFEAT }
    private final java.util.ArrayDeque<BossTalk> bossTalks = new java.util.ArrayDeque<>();   // QUEUE of conversations waiting to be shown
    private final java.util.Set<Integer> metBosses = new java.util.HashSet<>();            // areas whose boss already introduced himself (a retry skips it)
    private final List<double[]> ambushes = new ArrayList<>();         // graves that open when Bokbok walks by: {x, floor y, kind}
    private static final char[] AMBUSH_KINDS = { 'A', 'X', 'T', 'A', 'X', 'T' };
    private final List<Entity> hazards = new ArrayList<>();          // enemy attacks that travel (soil waves)
    private double safeX, safeY;                                       // the last solid ground Bokbok stood on (where he returns after falling in a pit)
    private double flip;                                               // 0 = normal, 1 = world turned upside-down (the curse)
    private final Liniment liniment = new Liniment();
    private final Particles particles = new Particles();
    private final Random rng = new Random();

    private Level level;
    private Dwende dwende;
    private boolean[] seenCols = new boolean[0];                        // the columns of the area Bokbok has been near (fog of war on the map)
    private Portal portal;
    private TutorialGuide guide;
    private int levelNumber;
    private double cam;
    public static final int BANNER_FRAMES = 190;                       // how long the title of an area stays
    private int shake, hitStop, banner;
    private boolean levelComplete;
    private long frame;
    private int hurtFlash;
    private double arena;                                        // 0..1: how much the boss arena staging (runes, dark edges) is showing
    private final Lighting lighting = new Lighting(VIEW_W, VIEW_H);

    public World(Input input) {
        this.input = input;
        loadLevel(GameConfig.START_LEVEL);
    }

    public void loadLevel(int n) {
        seenCols = new boolean[0];
        bossTalks.clear();
        player.setCurse(Player.Curse.NONE);                  // a dwende's curse ends with the area
        levelNumber = n;
        player.setOutfitTier(n);
        level = LevelData.build(n);
        enemies.clear();
        projectiles.clear();
        pickups.clear();
        corpses.clear();
        hazards.clear();
        pendingEnemies.clear();
        ambushes.clear();
        smoke = 0;
        flip = 0;
        particles.clear();
        dwende = null;
        portal = null;
        levelComplete = false;
        shake = 0;
        hitStop = 0;
        banner = BANNER_FRAMES;
        guide = (n == 0) ? new TutorialGuide() : null;
        for (Level.Spawn s : level.getSpawns()) {
            double x = s.getCol() * Level.TILE;
            double bottom = (s.getRow() + 1) * Level.TILE;
            char t = s.getType();
            if (t == 'P') {
                player.respawn(x + 3, bottom - player.getHeight());
                safeX = player.getX(); safeY = player.getY();
            } else if (t == 'W') {
                dwende = new Dwende(x, 0, RewardFactory.forLevel(n), LevelData.getHint(n), n);
                dwende.setY(bottom - dwende.getHeight());
            } else if (t == 'R') {
                ambushes.add(new double[] { x, bottom, ambushes.size() });
            } else if (t == '^') {
                hazards.add(new Spikes(x + 2, bottom - 9, level.getTheme().getIndex()));
            } else if (t == 'O') {
                portal = new Portal(x, 0);
                portal.setY(bottom - portal.getHeight());
            } else {
                Enemy e = EnemyFactory.create(t, x, 0);
                if (e != null) {
                    e.setY(bottom - e.getHeight());
                    enemies.add(e);
                }
            }
        }
        cam = targetCamera();
        level.prepare(VIEW_W, VIEW_H);                  // paint the scenery once, so drawing stays fast
        liniment.update(player, enemies);
    }

    // ------------------------------------------------------------ update
    public void update() {
        frame++;
        if (hurtFlash > 0) hurtFlash--;
        if (hitStop > 0) {            // "hit stop": a tiny freeze that makes hits feel powerful
            hitStop--;
            particles.update();
            return;
        }
        player.update(this);
        for (Enemy e : enemies) e.update(this);
        watchBoss();
        updateArena();
        if (levelNumber < 4 && enemies.size() <= 2) for (Enemy e : enemies) e.setHunting(true);     // the last two hunt Bokbok down
        discoverSights();
        if (!ambushes.isEmpty()) updateAmbushes();
        if (!pendingEnemies.isEmpty()) { enemies.addAll(pendingEnemies); pendingEnemies.clear(); }
        if (levelNumber == 3 && frame % 540 == 300 && !enemies.isEmpty()) whisper();
        if (smoke > 0) smoke--;
        for (Projectile p : projectiles) p.update(this);
        for (Entity h : hazards) h.update(this);
        hazards.removeIf(h -> !h.isAlive());
        double flipTarget = player.getReversedFrames() > 0 ? 1 : 0;
        flip += Math.max(-0.05, Math.min(0.05, flipTarget - flip));
        for (Pickup p : pickups) p.update(this);
        if (portal != null) portal.update(this);
        if (dwende != null) dwende.update(this);

        for (Enemy e : enemies) {                                      // a monster that falls into a pit is gone for good (so the portal can still open)
            if (e.isAlive() && !e.isBoss() && e.getY() > level.getHeightPx() + 24) {
                e.setHealth(0);
                particles.fx("spiritSmoke", e.getCenterX(), level.getHeightPx() - 10, 1.4);
            }
        }
        for (Iterator<Enemy> it = enemies.iterator(); it.hasNext();) {
            Enemy e = it.next();
            if (!e.isAlive()) {
                it.remove();
                if (e.getY() <= level.getHeightPx() + 24) onEnemyKilled(e);          // (no drops or fanfare for one that fell)
            }
        }
        for (Corpse c : corpses) c.update(this);
        corpses.removeIf(Corpse::isDone);
        projectiles.removeIf(p -> !p.isAlive());
        pickups.removeIf(p -> !p.isAlive());

        for (Enemy e : enemies) {
            if (e.getTouchDamage() > 0 && player.getBounds().intersects(e.getBounds())) {
                hurtPlayer(e.getTouchDamage(), e.getCenterX(), 1.8, -2.5);
            }
        }
        trackSafeGround();
        markSeen();
        if (player.getY() > level.getHeightPx() + 24) fellInPit();

        if (player.consumeLevelUp()) {
            particles.text(player.getCenterX(), player.getY() - 14, "LEVEL UP! Lv " + player.getLevel(), new Color(255, 240, 120));
            particles.burst(player.getCenterX(), player.getCenterY(), new Color(255, 240, 120), 40, 2.8);
            particles.ring(player.getCenterX(), player.getCenterY() + 6, new Color(255, 240, 120), 34, 26);
            particles.ring(player.getCenterX(), player.getCenterY() + 6, new Color(255, 255, 255), 22, 18);
            particles.glow(player.getCenterX(), player.getCenterY(), new Color(255, 230, 120), 40, 20);
            particles.fx("magic", player.getCenterX(), player.getY() + player.getHeight() - 12, 3.6);
            particles.fx("hit", player.getCenterX(), player.getCenterY(), 2.6);
            GameAudio.play(Cue.LEVEL_UP);
        }

        // The portal opens ONLY when every enemy is dead.
        if (portal != null && !portal.isOpen() && enemies.isEmpty() && ambushes.isEmpty() && pendingEnemies.isEmpty()) {
            portal.setOpen(true);
            EventBus.get().publish(EventBus.GameEvent.PORTAL_OPENED);
            particles.text(portal.getCenterX(), portal.getY() - 8, "PORTAL OPENED!", new Color(200, 160, 255));
            particles.burst(portal.getCenterX(), portal.getCenterY(), new Color(190, 140, 255), 40, 2.8);
            particles.ring(portal.getCenterX(), portal.getCenterY(), new Color(210, 170, 255), 44, 28);
            particles.glow(portal.getCenterX(), portal.getCenterY(), new Color(190, 140, 255), 50, 22);
            shake(6);
            GameAudio.play(Cue.PORTAL_OPEN);
        }
        if (portal != null && portal.isOpen() && player.getBounds().intersects(portal.getBounds())) {
            levelComplete = true;
        }

        if (guide != null) guide.update(this);
        liniment.update(player, enemies);
        particles.update();
        if (shake > 0) shake--;
        if (banner > 0) banner--;
        cam += (targetCamera() - cam) * 0.1;           // smooth camera
    }

    /** Remembers solid ground with no spikes next to it, so a fall into a pit only costs a little health. */
    private void trackSafeGround() {
        if (frame % 8 != 0 || !player.isOnGround() || player.getReversedFrames() > 0) return;
        double fx1 = player.getX() + 1, fx2 = player.getX() + player.getWidth() - 1, fy = player.getY() + player.getHeight() + 2;
        if (!level.collides(fx1, fy, 1, 1) || !level.collides(fx2, fy, 1, 1)) return;          // standing on the very edge of a pit
        for (Entity h : hazards) if (h instanceof Spikes && Math.abs(h.getCenterX() - player.getCenterX()) < 40) return;
        safeX = player.getX(); safeY = player.getY();
    }

    /** Bokbok fell into a pit: lose one heart and climb back out at the last safe place. */
    private void fellInPit() {
        player.takeDamage(1);
        if (!player.isAlive()) return;
        player.teleport(safeX, safeY);
        shake(8);
        hurtFlash = 28;
        particles.text(player.getCenterX(), player.getY() - 10, "Careful!", new Color(255, 140, 120));
        particles.ring(player.getCenterX(), player.getCenterY(), new Color(255, 120, 100), 24, 16);
        GameAudio.play(Cue.PIT_FALL);
        GameAudio.play(Cue.RESPAWN);
    }

    private static final String[] WHISPERS = { "...turn back...", "...he sees you...", "...join us...", "...they are watching...", "...you cannot leave...", "...so cold..." };

    /** The graveyard talks to Bokbok: a faint whisper floats up near him. */
    private void whisper() {
        particles.text(player.getCenterX() + (rng.nextInt(60) - 30), player.getY() - 22 - rng.nextInt(14), WHISPERS[rng.nextInt(WHISPERS.length)], new Color(176, 150, 196));
    }

    /** Graves open and monsters claw their way out when Bokbok walks close (or when only one monster is left, so none stay hidden). */
    private void updateAmbushes() {
        boolean force = enemies.size() + pendingEnemies.size() <= 1;
        for (Iterator<double[]> it = ambushes.iterator(); it.hasNext();) {
            double[] a = it.next();
            boolean close = Math.abs(player.getCenterX() - (a[0] + 8)) < 52 && Math.abs(player.getCenterY() - (a[1] - 8)) < 36;
            if (!force && !close) continue;
            it.remove();
            Enemy e = EnemyFactory.create(AMBUSH_KINDS[(int) a[2] % AMBUSH_KINDS.length], a[0], 0);
            if (e == null) continue;
            e.setY(a[1] - e.getHeight());
            particles.dust(a[0] + 8, a[1], 1, 8);
            particles.dust(a[0] + 8, a[1], -1, 8);
            particles.burst(a[0] + 8, a[1] - 4, new Color(70, 52, 40), 18, 2.2);
            particles.ring(a[0] + 8, a[1] - 2, new Color(150, 120, 100), 30, 20);
            particles.fx("dust", a[0] + 8, a[1] - 8, 1.6);
            particles.text(a[0] + 8, a[1] - e.getHeight() - 8, "!", new Color(255, 60, 50));
            shake(7);
            GameAudio.playAt(e.getAlertCue(), a[0], a[1]);
            pendingEnemies.add(e);
        }
    }

    /** Adds creatures to Lola's book the first time they come into view. */
    private void discoverSights() {
        if (frame % 6 != 0) return;
        double mid = cam + VIEW_W / 2.0, half = VIEW_W / 2.0 + 8;
        for (Enemy e : enemies) {
            if (Math.abs(e.getCenterX() - mid) > half) continue;
            if (e instanceof Kapre && ((Kapre) e).isVanished()) continue;
            Bestiary.discover(Bestiary.idFor(e));
        }
        if (dwende != null && dwende.isShown() && Math.abs(dwende.getCenterX() - mid) < half) Bestiary.discover("duwende");
    }

    /** Monsters still to be defeated, including the ones hiding in graves. */
    public int getEnemiesLeft() { return enemies.size() + pendingEnemies.size() + ambushes.size(); }

    /** Everything that happens when Bokbok is really hurt: damage, knock-back, red flash, blood and a hit sound. */
    public boolean hurtPlayer(int dmg, double fromX, double knockSpeed, double lift) {
        if (!player.hurt(dmg, fromX, knockSpeed, lift)) return false;
        shake(6);
        hitStop = Math.max(hitStop, 3);
        hurtFlash = 28;
        int away = player.getCenterX() >= fromX ? 1 : -1;
        particles.spray(player.getCenterX(), player.getCenterY(), away, new Color(255, 70, 70), 14, 2.4);
        particles.ring(player.getCenterX(), player.getCenterY(), new Color(255, 90, 90), 16, 14);
        particles.glow(player.getCenterX(), player.getCenterY(), new Color(255, 80, 80), 20, 8);
        GameAudio.play(Cue.PLAYER_HURT);
        return true;
    }

    /** The Tikbalang's curse: Bokbok's keys are reversed and the world turns upside-down for a while. */
    public void curse(int frames) { player.reverseControls(frames); }

    public void addHazard(Entity h) { hazards.add(h); }

    /** Adds a monster in the middle of the update (it joins the fight next frame). */
    public void spawnEnemy(Enemy e) { pendingEnemies.add(e); }

    /** The Kapre's smoke: Bokbok can hardly see for this many frames. */
    public void startSmoke(int frames) { smoke = Math.max(smoke, frames); }
    public int getSmokeFrames() { return smoke; }
    public boolean isFlipped() { return flip > 0.5; }

    private double targetCamera() {
        double t = player.getCenterX() - VIEW_W / 2.0 + (player.isFacingRight() ? 18 : -18);
        return Math.max(0, Math.min(t, level.getWidthPx() - VIEW_W));
    }

    /** The boss arena fades in while a living boss is near, and fades out when it falls or Bokbok leaves. */
    private void updateArena() {
        Enemy b = findBoss();
        double target = b != null && b.isAlive() && player.isAlive() && player.distanceTo(b) < 175 ? 1 : 0;
        arena += (target - arena) * (target > arena ? 0.035 : 0.06);
        if (arena < 0.004) arena = 0;
    }

    /** A glowing ritual circle on the floor under the boss: two pixel rings, turning marks and a pulse. */
    private void drawArenaRunes(Graphics2D g, int camI) {
        Enemy b = findBoss();
        if (arena <= 0 || b == null) return;
        Color aura = b.getAuraColor() != null ? b.getAuraColor() : new Color(255, 120, 40);
        double cx = b.getCenterX() - camI, fy = b.getY() + b.getHeight() - 1;
        int col = (int) (b.getCenterX() / Level.TILE);                                         // the ring lies on the floor below the boss, even while it leaps
        for (int r = Math.max(0, (int) ((b.getY() + b.getHeight() - 2) / Level.TILE)); r < level.getHeightPx() / Level.TILE; r++) if (level.isSolid(col, r)) { fy = r * Level.TILE - 1; break; }
        g.setColor(new Color(aura.getRed(), aura.getGreen(), aura.getBlue(), (int) (arena * 34)));
        g.fillOval((int) (cx - 52), (int) (fy - 7), 104, 14);
        double pulse = 0.75 + 0.25 * Math.sin(frame * 0.08);
        for (int ring = 0; ring < 2; ring++) {
            double rx = ring == 0 ? 52 : 36, ry = ring == 0 ? 7 : 4.6;
            int n = ring == 0 ? 120 : 84;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                boolean mark = ring == 0 ? ((i + frame / 5) % 10 < 2) : ((i - frame / 4 + 1000) % 12 < 2);
                int al = (int) (arena * (mark ? 255 : 190) * pulse);
                g.setColor(new Color(aura.getRed(), aura.getGreen(), aura.getBlue(), Math.min(255, al)));
                g.fillRect((int) Math.round(cx + Math.cos(a) * rx), (int) Math.round(fy + Math.sin(a) * ry), 1, mark ? 2 : 1);
            }
        }
        for (int i = 0; i < 6; i++) {                                                         // six small flames-dots standing on the outer ring
            double a = Math.PI * 2 * i / 6 + frame * 0.004;
            int al = (int) (arena * 220 * (0.6 + 0.4 * Math.sin(frame * 0.2 + i)));
            double x = cx + Math.cos(a) * 52, y = fy + Math.sin(a) * 7;
            g.setColor(new Color(255, 220, 140, Math.max(0, al))); g.fillRect((int) x, (int) y - 3, 1, 2);
            g.setColor(new Color(aura.getRed(), aura.getGreen(), aura.getBlue(), Math.max(0, al / 2))); g.fillRect((int) x - 1, (int) y - 4, 3, 1);
        }
    }

    /** Starts the boss conversation when the hero first comes close (the one at the end is queued when the boss dies). */
    private void watchBoss() {
        if (metBosses.contains(levelNumber) || !player.isAlive()) return;
        for (Enemy e : enemies) {
            if (e.isBoss() && e.isAlive() && player.distanceTo(e) < 175) {
                metBosses.add(levelNumber);
                bossTalks.add(BossTalk.ENCOUNTER);
                return;
            }
        }
    }

    /** The next boss conversation waiting to be shown (null = none). */
    public BossTalk pollBossTalk() { return bossTalks.pollFirst(); }
    public boolean hasBossTalk() { return !bossTalks.isEmpty(); }

    private void onEnemyKilled(Enemy e) {
        for (Pickup d : e.rollDrops(rng)) {
            d.launch(rng.nextDouble() * 3 - 1.5, -2 - rng.nextDouble() * 2);
            placeFree(d);
            pickups.add(d);
        }
        Corpse body = e.makeCorpse();
        if (body != null) corpses.add(body.scaled(e.getSpriteScale()));
        double cx = e.getCenterX(), cy = e.getCenterY();
        particles.burst(cx, cy, e.getBloodColor(), 28, 2.6);
        particles.burst(cx, cy, new Color(235, 235, 255), 14, 2.0);
        particles.ring(cx, cy, new Color(255, 255, 255), e.isBoss() ? 50 : 20, e.isBoss() ? 30 : 16);
        particles.glow(cx, cy, new Color(255, 240, 200), e.isBoss() ? 54 : 24, 10);
        particles.dust(cx, e.getY() + e.getHeight(), 1, 4);
        particles.dust(cx, e.getY() + e.getHeight(), -1, 4);
        particles.fx(e.isBoss() ? "hitBurst" : "spiritSmoke", cx, cy, e.isBoss() ? 4.0 : 1.4);
        if (e.isBoss()) {
            particles.fx("fire", cx, cy, 5.0);
            particles.ring(cx, cy, e.getBloodColor(), 70, 40);
            particles.burst(cx, cy, new Color(255, 200, 120), 60, 3.4);
            shake(16);
        }
        shake(5);
        hitStop = Math.max(hitStop, 4);
        player.getStats().add(StatType.KILL);
        GameAudio.playAt(Cue.ENEMY_DEFEAT, e.getCenterX(), e.getCenterY(), 0.7);
        if (e.getDeathCue() != null) GameAudio.playAt(e.getDeathCue(), e.getCenterX(), e.getCenterY());          // its last cry
        if (e.isBoss()) bossTalks.add(BossTalk.DEFEAT);
        if (e.isBoss()) GameAudio.play(Cue.SEAL_RESTORE);                     // a boss falls: the seal is restored
    }

    /** Makes sure a drop never spawns inside a wall. */
    private void placeFree(Pickup d) {
        if (!level.collides(d.getX(), d.getY(), d.getWidth(), d.getHeight())) return;
        for (int dy = 4; dy <= 96; dy += 4) {
            if (!level.collides(d.getX(), d.getY() - dy, d.getWidth(), d.getHeight())) {
                d.setY(d.getY() - dy);
                return;
            }
        }
        d.setX(player.getX());
        d.setY(player.getY());
    }

    /** Called by Enemy.hit(): sparks, damage number, sound and a tiny freeze. */
    public void onEnemyHit(Enemy e, int dmg, double multiplier) {
        int dir = e.getCenterX() >= player.getCenterX() ? 1 : -1;            // sparks fly away from the attacker
        particles.spray(e.getCenterX(), e.getCenterY(), dir, e.getBloodColor(), 9, 2.3);
        particles.burst(e.getCenterX(), e.getCenterY(), new Color(255, 240, 180), 6, 1.8);
        particles.fx("hitBurst", e.getCenterX(), e.getCenterY(), 0.9 + Math.min(1.2, dmg * 0.15));
        particles.glow(e.getCenterX(), e.getCenterY(), new Color(255, 232, 170), 14, 6);
        if (multiplier > 1.2) particles.ring(e.getCenterX(), e.getCenterY(), new Color(255, 210, 80), 16, 12);
        Color c = multiplier > 1.2 ? new Color(255, 200, 60) : multiplier < 0.9 ? new Color(160, 160, 170) : Color.WHITE;
        particles.text(e.getCenterX(), e.getY() - 4, String.valueOf(dmg), c);
        hitStop = Math.max(hitStop, 2);
        GameAudio.playAt(Cue.ITAK_HIT, e.getCenterX(), e.getCenterY(), multiplier > 1.2 ? 1.0 : 0.85);
    }

    // ------------------------------------------------------------ draw
    public void draw(Graphics2D g) {
        double camD = cam;
        int camI = (int) Math.floor(camD);
        double frac = camD - camI;                                   // smooth, sub-pixel scrolling
        double sx = 0, sy = 0;
        if (shake > 0) {
            double m = Math.min(3.2, 1 + shake / 4.0);
            sx = (rng.nextDouble() * 2 - 1) * m;
            sy = (rng.nextDouble() * 2 - 1) * m;
        }
        Theme mood = Theme.forLevel(levelNumber);
        int theme = mood.getIndex();
        java.awt.geom.AffineTransform base = g.getTransform();
        if (flip > 0.001) {                                           // the curse: the whole world turns upside-down (with a flip in between)
            g.translate(0, VIEW_H / 2.0);
            g.scale(1, Math.cos(Math.PI * flip));
            g.translate(0, -VIEW_H / 2.0);
        }
        g.translate(sx - frac, sy);
        level.draw(g, camI, VIEW_W, VIEW_H, frame);

        for (Corpse c : corpses) c.draw(g, camI);
        drawArenaRunes(g, camI);
        for (Enemy e : enemies) {                                     // every monster has its own eerie glow (behind it)
            Color aura = e.getAuraColor();
            if (aura != null) lighting.glow(g, e.getCenterX() - camI, e.getCenterY(), e.getAuraRadius(), aura, (int) ((e.isBoss() ? 85 : 58) * mood.getGlowStrength()));
        }
        List<Entity> list = new ArrayList<>();
        if (portal != null) list.add(portal);
        if (dwende != null) list.add(dwende);
        list.addAll(pickups);
        list.addAll(enemies);
        list.addAll(projectiles);
        list.addAll(hazards);
        list.add(player);
        list.sort(Comparator.comparingInt(Entity::getDrawOrder));     // z-order sort
        for (Entity e : list) e.draw(g, camI);
        for (Enemy e : enemies) e.drawOverlay(g, camI);
        particles.draw(g, camI);
        level.drawForeground(g, VIEW_W, VIEW_H, camD);
        if (!level.usesEnvArt()) Ambience.draw(g, theme, camD, VIEW_W, VIEW_H, frame);        // the art packs bring their own particles and foreground
        g.translate(-(sx - frac), -sy);

        drawLights(g, theme, camD);
        drawVignette(g);
        if (smoke > 0) drawSmoke(g, camD);
        if (flip > 0.001) drawCurseTint(g);
        g.setTransform(base);
    }

    /** The Kapre's smoke: a thick grey cloud over the whole screen with only a small clear patch around Bokbok. */
    private void drawSmoke(Graphics2D g, double camD) {
        final int total = Kapre.SMOKE_FRAMES;
        double in = Math.min(1.0, (total - smoke) / 18.0), out = Math.min(1.0, smoke / 40.0), k = Math.min(in, out);   // thickens fast, thins slowly
        int alpha = (int) (238 * k);
        double px = player.getCenterX() - camD, py = player.getCenterY();
        float r = (float) (30 + 16 * (1 - k));
        g.setPaint(new RadialGradientPaint(new Point2D.Float((float) px, (float) py), r * 2.2f, new float[] { 0.25f, 1f },
                new Color[] { new Color(34, 32, 36, (int) (alpha * 0.18)), new Color(34, 32, 36, alpha) }));
        g.fillRect(0, 0, VIEW_W, VIEW_H);
        for (int i = 0; i < 14; i++) {                                              // slow swirling puffs (soft edges)
            double x = ((i * 53 + frame * (0.35 + (i % 3) * 0.15)) % (VIEW_W + 120)) - 60, y = 14 + (i * 37) % (VIEW_H - 20) + Math.sin(frame * 0.03 + i) * 6;
            float pr = 30 + (i % 4) * 6;
            g.setPaint(new RadialGradientPaint(new Point2D.Float((float) x, (float) y), pr, new float[] { 0f, 1f },
                    new Color[] { new Color(120, 118, 126, (int) (90 * k)), new Color(120, 118, 126, 0) }));
            g.fill(new java.awt.geom.Ellipse2D.Double(x - pr, y - pr * 0.7, pr * 2, pr * 1.4));
        }
        g.setPaint(Color.WHITE);
    }

    /** Purple haze while Bokbok is cursed. */
    private void drawCurseTint(Graphics2D g) {
        int a = (int) (flip * (46 + 18 * Math.sin(frame * 0.12)));
        g.setColor(new Color(150, 60, 210, Math.max(0, a)));
        g.fillRect(0, 0, VIEW_W, VIEW_H);
    }

    /** Darkness with glowing holes for every light, plus warm coloured glows. */
    private void drawLights(Graphics2D g, int theme, double camD) {
        if (!GameSettings.isLightingOn()) { drawGlowsOnly(g, camD); return; }
        Theme mood = Theme.forLevel(levelNumber);
        lighting.begin(mood.getDarkness(), mood.getTint(), mood.getVignette());
        for (double[] f : level.getGroundFires()) if (Math.abs(f[0] - camD - VIEW_W / 2.0) < VIEW_W / 2.0 + 60) lighting.punch(f[0] - camD, f[1] - 8, 52, 0.95);   // bonfires light the night
        double px = player.getCenterX() - camD, py = player.getCenterY();
        double ls = mood.getLightScale();
        lighting.punch(px, py, 84 * ls, 1.0);
        lighting.punch(px, py, 30 * ls, 0.5);
        if (portal != null) lighting.punch(portal.getCenterX() - camD, portal.getCenterY(), portal.isOpen() ? 70 : 28, 0.95);
        if (dwende != null) lighting.punch(dwende.getCenterX() - camD, dwende.getCenterY(), 46, 0.95);
        for (Enemy e : enemies) {
            double r = e.getAuraColor() == null ? 15 : e.getAuraRadius() * (e.isBoss() ? 1.3 : 0.9);
            lighting.punch(e.getCenterX() - camD, e.getCenterY(), r, 0.7);
        }
        if (player.hasPandaySword()) lighting.punch(px, py, 52, 0.7);
        for (Projectile p : projectiles) lighting.punch(p.getCenterX() - camD, p.getCenterY(), 24, 0.9);
        for (Entity h : hazards) if (!(h instanceof Spikes)) lighting.punch(h.getCenterX() - camD, h.getCenterY(), 26, 0.9);
        for (Pickup p : pickups) lighting.punch(p.getCenterX() - camD, p.getCenterY(), 16, 0.85);
        lighting.render(g);

        drawGlowsOnly(g, camD);
    }

    /** Coloured glows (lantern, portal, magic, fire). */
    private void drawGlowsOnly(Graphics2D g, double camD) {
        for (double[] f : level.getGroundFires()) {                  // warm, flickering glow of the bonfires
            if (Math.abs(f[0] - camD - VIEW_W / 2.0) > VIEW_W / 2.0 + 60) continue;
            double flick = 0.8 + 0.2 * Math.sin(frame * 0.3 + f[0]);
            lighting.glow(g, f[0] - camD, f[1] - 8, 46, new Color(255, 120, 40), (int) (110 * flick));
        }
        double px = player.getCenterX() - camD, py = player.getCenterY();
        if (dwende != null) lighting.glow(g, dwende.getCenterX() - camD + (dwende.isFacingRight() ? 6 : -6), dwende.getCenterY(), 30, new Color(255, 200, 110), 80);
        if (portal != null) {
            if (portal.isOpen()) lighting.glow(g, portal.getCenterX() - camD, portal.getCenterY(), 58, new Color(180, 120, 255), 100 + (int) (30 * Math.sin(frame * 0.1)));
            else lighting.glow(g, portal.getCenterX() - camD, portal.getCenterY(), 26, new Color(200, 40, 40), 40);
        }
        if (player.hasPandaySword() && player.isAlive())                                  // the Espada lights up its owner
            lighting.glow(g, px + (player.isFacingRight() ? 7 : -7), py + 1, player.isSlamming() ? 44 : 26, new Color(70, 160, 255), 105);
        for (Projectile p : projectiles) lighting.glow(g, p.getCenterX() - camD, p.getCenterY(), 18, p.getGlowColor(), 120);
        for (Entity h : hazards) if (!(h instanceof Spikes)) lighting.glow(g, h.getCenterX() - camD, h.getCenterY(), 22, new Color(255, 120, 50), 110);
        for (Pickup p : pickups) {
            Color c = p instanceof XpOrb ? new Color(255, 220, 90) : p instanceof HpPotionPickup ? new Color(255, 90, 100) : new Color(100, 150, 255);
            lighting.glow(g, p.getCenterX() - camD, p.getCenterY(), 12, c, 90);
        }
        if (player.getOutfitTier() >= 5) lighting.glow(g, px, py - 2, 14, new Color(90, 230, 255), 70);
    }

    /** Hard-edged pixel vignette: a quick white-red flash and claw scratches when hurt, and a heartbeat pulse at one heart. */
    private void drawVignette(Graphics2D g) {
        if (arena > 0) {                                                  // the arena closes in: dark stepped edges (no smooth gradient)
            for (int i = 0; i < 5; i++) {
                int w = 26 - i * 5, a = (int) (arena * (125 - i * 22));
                if (w <= 0 || a <= 0) continue;
                g.setColor(new Color(0, 0, 0, a));
                g.fillRect(0, 0, w, VIEW_H); g.fillRect(VIEW_W - w, 0, w, VIEW_H);
                g.fillRect(0, 0, VIEW_W, w / 2); g.fillRect(0, VIEW_H - w / 2, VIEW_W, w / 2);
            }
        }
        float strength = 0;
        if (hurtFlash > 0) strength = Math.max(strength, hurtFlash / 28f);
        boolean low = player.getMaxHealth() > 1 && player.getHealth() <= 1 && player.isAlive();
        if (low) {
            double beat = Math.max(0, Math.sin(frame * 0.12)); beat = beat * beat * beat;
            strength = Math.max(strength, (float) (0.28 + 0.3 * beat));
        }
        if (strength <= 0) return;
        int age = 28 - hurtFlash;
        if (hurtFlash > 0 && age < 4) {                       // the instant of impact
            g.setColor(new Color(255, 235, 225, 120 - age * 30));
            g.fillRect(0, 0, VIEW_W, VIEW_H);
        }
        // stepped bands, thickest at the screen edge (no smooth gradient: it stays pixel art)
        for (int i = 0; i < 6; i++) {
            int t = 2 + i * 3;
            int alpha = (int) (Math.min(1f, strength) * (95 - i * 12));
            if (alpha <= 0) continue;
            g.setColor(new Color(170 - i * 8, 0, 6, Math.min(230, alpha)));
            int w = 9 - i * 1;
            if (w <= 0) continue;
            g.fillRect(0, 0, VIEW_W, Math.max(1, w / 2 + 1));
            g.fillRect(0, VIEW_H - Math.max(1, w / 2 + 1), VIEW_W, Math.max(1, w / 2 + 1));
            g.fillRect(0, 0, w, VIEW_H);
            g.fillRect(VIEW_W - w, 0, w, VIEW_H);
        }
        if (hurtFlash > 8) {                                  // three claw scratches that fade away
            int a2 = Math.min(255, (hurtFlash - 8) * 14);
            g.setColor(new Color(255, 110, 100, a2));
            for (int k = 0; k < 3; k++) {
                int x0 = 238 + k * 9, y0 = 22 + k * 3;
                for (int d = 0; d < 46; d++) g.fillRect(x0 + d / 2 - (int) (d * 0.1), y0 + d, 1, 1);
            }
            g.setColor(new Color(40, 0, 0, a2));
            for (int k = 0; k < 3; k++) {
                int x0 = 239 + k * 9, y0 = 22 + k * 3;
                for (int d = 6; d < 40; d++) g.fillRect(x0 + d / 2 - (int) (d * 0.1) + 1, y0 + d, 1, 1);
            }
        }
    }

    // ------------------------------------------------------------ queries
    public int getCameraX() { return (int) Math.floor(cam); }

    public boolean isNearDwende() { return dwende != null && player.distanceTo(dwende) < 28; }
    public boolean isPortalOpen() { return portal != null && portal.isOpen(); }
    public boolean isLevelComplete() { return levelComplete; }

    public Enemy findBoss() {
        for (Enemy e : enemies) if (e.isBoss()) return e;
        return null;
    }

    public void addProjectile(Projectile p) { projectiles.add(p); }
    public void shake(int frames) { if (GameSettings.isShakeOn()) shake = Math.max(shake, frames); }

    public Input getInput() { return input; }
    public Player getPlayer() { return player; }
    public Level getLevel() { return level; }
    public Portal getPortal() { return portal; }
    /** Which columns of the area Bokbok has seen so far (for the map). */
    public boolean[] getSeenColumns() { return seenCols; }

    private void markSeen() {
        int cols = level.getWidthPx() / Level.TILE;
        if (seenCols.length != cols) seenCols = new boolean[cols];
        int pc = (int) (player.getCenterX() / Level.TILE);
        for (int c = Math.max(0, pc - 14); c <= Math.min(cols - 1, pc + 14); c++) seenCols[c] = true;       // a little more than the screen shows
    }
    public Dwende getDwende() { return dwende; }
    public List<Enemy> getEnemies() { return enemies; }
    public Liniment getLiniment() { return liniment; }
    public Particles getParticles() { return particles; }
    public TutorialGuide getGuide() { return guide; }
    public int getLevelNumber() { return levelNumber; }
    public int getBanner() { return banner; }
}

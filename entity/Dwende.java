package sugilanon.entity;

import sugilanon.audio.*;
import sugilanon.world.*;
import sugilanon.player.*;
import sugilanon.art.*;
import sugilanon.story.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Queue;

/**
 * Dwende (NPC): lives in a mushroom house. He gives a free HINT about the level,
 * and a Reward (item) if Bokbok answers his bugtong. He never blocks the portal.
 */
public class Dwende extends Entity implements Quiz {
    private final Queue<Riddle> riddles;
    private int rightAnswers, wrongAnswers;
    private final Reward reward;
    private final String hint;
    private boolean solved;
    private int age;
    private int presence;                     // 0 = only the mushroom cap shows .. FULL = house up and dwende outside
    private boolean visitor;                  // is the hero close to the house?

    // timeline of `presence`: first the house pops up, then the dwende walks out of the door (leaving plays it backwards)
    private static final int RISE = 18, OUT_AT = 20, FULL = 44;
    private static final double HOUSE_X = 23;                        // house middle, to the right of the dwende's spot
    private static final double NEAR_X = 56, NEAR_Y = 40, SCALE = 1.0;       // 1.0 = about two thirds of the hero (drawn at 1.5)

    public Dwende(double x, double y, Reward reward, String hint, int area) {
        super(x, y, 10, 12, 1);
        this.riddles = RiddleBank.forArea(area);
        this.reward = reward;
        this.hint = hint;
    }

    public Riddle getCurrent() { return riddles.peek(); }
    @Override public Riddle current() { return getCurrent(); }
    public Reward getReward() { return reward; }
    public String getHint() { return hint; }
    public boolean isSolved() { return solved; }
    /** True once the dwende has come out (even partly). While hidden, only the mushroom can be seen. */
    public boolean isShown() { return presence > OUT_AT; }

    public int getRightAnswers() { return rightAnswers; }
    public int getWrongAnswers() { return wrongAnswers; }
    public boolean isFlawless() { return wrongAnswers == 0; }

    /** Every bugtong is asked ONCE. A right answer ends the quiz (reward); a wrong one brings the next; after the third the quiz is over. */
    @Override
    public boolean answer(int choice) {
        Riddle r = riddles.poll();
        boolean right = r != null && r.isCorrect(choice);
        if (right) rightAnswers++; else wrongAnswers++;
        if (right || riddles.isEmpty()) solved = true;                     // a right answer ends it; so do three wrong ones
        return right;
    }

    /** How many bugtong are still to come (including the one being asked). */
    public int questionsLeft() { return riddles.size(); }

    @Override public int getDrawOrder() { return 2; }
    @Override
    public void update(World world) {
        age++;
        Player player = world.getPlayer();
        double dx = player.getCenterX() - (getX() + HOUSE_X), dy = player.getCenterY() - getCenterY();    // distance from the HOUSE
        boolean near = Math.abs(dx) < NEAR_X && Math.abs(dy) < NEAR_Y;
        if (near != visitor) {                                        // a puff of leaves and sparkles when coming out or going in
            visitor = near;
            GameAudio.playAt(near ? Cue.MUSHROOM_POP : Cue.MUSHROOM_HIDE, getX() + HOUSE_X, getY() + getHeight());
            world.getParticles().burst(getX() + HOUSE_X, getY() + getHeight() - 6, new Color(190, 235, 120), 18, 1.6);
            if (near) world.getParticles().fx("magic", getX() + HOUSE_X, getY() + getHeight() - 8, 1.6);
            world.getParticles().dust(getX() + HOUSE_X - 12, getY() + getHeight(), -1, 5);
            world.getParticles().dust(getX() + HOUSE_X + 12, getY() + getHeight(), 1, 5);
        }
        presence = Math.max(0, Math.min(FULL, presence + (near ? 1 : -1)));
        facingRight = player.getCenterX() > getCenterX();             // looks at the hero
    }

    /** "Back out" easing: shoots a little past 1 and settles, which makes the pop feel springy. */
    private static double pop(double t) {
        double u = t - 1;
        return 1 + u * u * (2.4 * u + 1.4);
    }

    @Override
    public void draw(Graphics2D g, int camX) {
        int base = (int) getY() + getHeight();
        double rise = presence <= 0 ? 0 : presence >= RISE ? 1 : pop(presence / (double) RISE);
        MushroomHouse.draw(g, getX() - camX + HOUSE_X, base, rise, presence > OUT_AT - 3 && presence < FULL);

        if (!isShown()) return;                                       // nobody outside yet
        drawSelf(g, camX, base);

        if (!solved && presence == FULL) {                            // bobbing "!" = there is an item for you
            int bob = (int) Math.round(Math.sin(age * 0.12) * 2);
            g.setColor(new Color(255, 230, 90));
            g.fillRect((int) getX() - camX + 4, (int) getY() - 10 + bob, 2, 5);
            g.fillRect((int) getX() - camX + 4, (int) getY() - 4 + bob, 2, 2);
        }
    }

    private void drawSelf(Graphics2D g, int camX, int base) {
        CreatureSheet sheet = CreatureSheet.get("Duwende");
        if (sheet == null) {                                          // sheet file missing: the old painted dwende
            Sprite old = SpriteBank.dwende();
            old.draw(g, getX() - camX + (getWidth() - old.getWidthUnits()) / 2.0, base - old.getHeightUnits(), age / 25, facingRight, false);
            return;
        }
        double out = (presence - OUT_AT) / (double) (FULL - OUT_AT);
        int frame;
        if (presence < FULL) {                                        // fading in / out
            CreatureSheet.Clip puff = sheet.clip("vanish");
            frame = puff.start + Math.max(0, puff.count - 1 - (int) (out * puff.count));
        } else {
            CreatureSheet.Clip clip = sheet.clip(age % 300 > 260 ? "happy" : "idle");      // now and then a happy hop
            frame = clip.frameAt(age % 300 > 260 ? age % 300 - 261 : age);
        }
        double doorX = getX() - camX + HOUSE_X + MushroomHouse.DOOR_OFFSET, standX = getX() - camX + getWidth() / 2.0;
        double cx = doorX + (standX - doorX) * out;                   // steps out of the door
        Object oldHint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        sheet.getSprite().draw(g, cx - 8 * SCALE, base - sheet.getFeetRow() * SCALE / Sprite.PX, frame, facingRight, false, SCALE);
        if (oldHint != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
    }
}

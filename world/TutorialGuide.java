package sugilanon.world;

import sugilanon.core.*;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.function.Predicate;

/**
 * Level 0 teacher. DATA STRUCTURE: a Queue of steps. One small tip is shown at a time. When the player does what it asks the tip
 * turns green and fades away; after a short quiet pause the next tip fades in. Tips for things already done are skipped.
 */
public class TutorialGuide {
    private static class Step {
        final String text;
        final Predicate<World> done;
        Step(String text, Predicate<World> done) { this.text = text; this.done = done; }
    }

    private enum Phase { WAIT, SHOW, DONE }

    private final Queue<Step> steps = new ArrayDeque<>();
    private final int total;
    private Phase phase = Phase.WAIT;
    private int delay = 150;                       // a quiet moment at the start of the level, before the first tip
    private int holdTimer;
    private double alpha;

    public TutorialGuide() {
        steps.add(new Step("Move with A / D (or the arrow keys).", w -> w.getPlayer().getStats().getMoved() > 60));
        steps.add(new Step("Jump with W / SPACE. Hold longer to jump higher.", w -> w.getPlayer().getStats().get(StatType.JUMP) >= 1));
        steps.add(new Step("Dash with SHIFT. You cannot be hurt while dashing!", w -> w.getPlayer().getStats().get(StatType.DASH) >= 1));
        steps.add(new Step("Hit a training dummy with J. Every hit refills your mana!", w -> w.getPlayer().getStats().get(StatType.HIT) >= 3));
        steps.add(new Step("Press U for Slash Wave (20 mana). It pierces enemies!", w -> w.getPlayer().getStats().get(StatType.SKILL) >= 1));
        steps.add(new Step("Walk over drops: red = HP potion, blue = mana potion, gold = XP.", w -> w.getPlayer().getStats().get(StatType.PICKUP) >= 2));
        steps.add(new Step("Drink potions: Z = HP potion, X = mana potion.", w -> w.getPlayer().getStats().get(StatType.POTION) >= 1));
        steps.add(new Step("The dwende lives up on the ledge. Climb up and talk to him with E.", w -> w.getPlayer().getStats().get(StatType.TALK) >= 1));
        steps.add(new Step("Sprinkle holy water with 1 (limited ammo). Ghosts hate it!", w -> w.getPlayer().getStats().get(StatType.THROW) >= 1));
        steps.add(new Step("Defeat ALL enemies. Only then will the portal open!", w -> w.isPortalOpen()));
        steps.add(new Step("The portal is open! Walk into it to start your journey.", w -> false));
        total = steps.size();
    }

    private void skipDone(World w) {
        while (steps.size() > 1 && steps.peek().done.test(w)) steps.poll();
    }

    public void update(World w) {
        switch (phase) {
            case WAIT:
                if (--delay <= 0) { skipDone(w); phase = Phase.SHOW; alpha = 0; }
                break;
            case SHOW:
                alpha = Math.min(1.0, alpha + 0.045);                               // fades in
                if (steps.size() > 1 && steps.peek().done.test(w)) { phase = Phase.DONE; holdTimer = 0; }
                break;
            default:                                                                 // DONE: stays a moment (green), then fades away
                holdTimer++;
                if (holdTimer > 28) alpha -= 0.04;
                if (alpha <= 0) { alpha = 0; steps.poll(); phase = Phase.WAIT; delay = 70; }
        }
    }

    /** 0 = nothing on screen, 1 = fully shown. */
    public double getAlpha() { return alpha; }
    public boolean isDone() { return phase == Phase.DONE; }

    public String getText() {
        Step s = steps.peek();
        return s == null ? "" : s.text;
    }

    public String getProgress() { return "TIP " + (total - steps.size() + 1) + "/" + total; }
}

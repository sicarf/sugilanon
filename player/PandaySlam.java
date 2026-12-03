package sugilanon.player;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;

/**
 * BLADE SLAM (INHERITANCE from Skill): the hero leaps, drives the Espada into the ground and a shockwave rolls out.
 * perform() only starts the leap; Player flies it and creates the Shockwave on landing.
 */
public class PandaySlam extends Skill {
    public PandaySlam() { super("Blade Slam", "4", 30, 360); }

    @Override
    protected void perform(World world, Player p) {
        p.startSlam();
        world.getParticles().dust(p.getCenterX(), p.getY() + p.getHeight(), 1, 5);
        world.getParticles().dust(p.getCenterX(), p.getY() + p.getHeight(), -1, 5);
        GameAudio.play(Cue.SLAM_LEAP);
    }
}

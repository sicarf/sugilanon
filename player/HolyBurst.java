package sugilanon.player;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.enemy.*;

import java.awt.Color;
import java.util.ArrayList;

/** Holy Burst (unlocked at level 3): an explosion of holy light around Bokbok. */
public class HolyBurst extends Skill {
    private static final double RADIUS = 70;

    public HolyBurst() { super("Burst", "3", 40, 60); }

    @Override
    protected void perform(World world, Player p) {
        for (Enemy e : new ArrayList<>(world.getEnemies())) {
            if (e.isAlive() && e.distanceTo(p) <= RADIUS) {
                e.hit(world, DamageType.HOLY_WATER, 3 + p.getPowerBonus(), p.getCenterX());
            }
        }
        world.getParticles().burst(p.getCenterX(), p.getCenterY(), new Color(255, 240, 160), 40, 3.2);
        world.getParticles().fx("magic", p.getCenterX(), p.getY() + p.getHeight() - 14, 4.5);          // a pillar of holy light
        world.getParticles().fx("hit", p.getCenterX(), p.getCenterY(), 3.5);
        world.shake(8);
        GameAudio.play(Cue.HOLY_BURST);
    }
}

package sugilanon.player;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.entity.*;


/** Holy water: sprinkled in a wide shower in front of the hero. Repels monsters, ghosts hate it. */
public class HolyWater extends Weapon {
    public HolyWater() {
        super("Holy Water", "Sprinkle it [1] over monsters. Ghosts fear it most!", DamageType.HOLY_WATER, 2, 25, 8);
    }

    @Override public String getHudName() { return "Holy Water"; }

    @Override
    protected void fire(World world, Player p) {
        world.addProjectile(new HolySpray(p, getDamage() + p.getPowerBonus()));      // a shower, not a thrown bottle
        p.getStats().add(StatType.THROW);
        GameAudio.play(Cue.SACRED_WATER);
    }
}

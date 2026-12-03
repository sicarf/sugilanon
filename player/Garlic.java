package sugilanon.player;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.entity.*;
import sugilanon.enemy.*;

import java.awt.Color;

/** Garlic (the "spice"): flies straight. Aswang and Manananggal cannot stand it. */
public class Garlic extends Weapon {
    public Garlic() {
        super("Bawang (Garlic)", "Throw it [2]. Aswang and Manananggal hate the smell!", DamageType.GARLIC, 2, 20, 10);
    }

    @Override
    protected void fire(World world, Player p) {
        double dir = p.isFacingRight() ? 1 : -1;
        world.addProjectile(new Projectile(p.getCenterX() - 2, p.getY() + 4, dir * 2.8, 0, 4, 4,
                getType(), getDamage() + p.getPowerBonus(), false, false, new Color(245, 245, 220), 35));
        p.getStats().add(StatType.THROW);
        GameAudio.play(Cue.SALT_THROW);
    }
}

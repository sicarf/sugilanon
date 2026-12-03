package sugilanon.player;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.entity.*;

import java.awt.Color;

/** Slash Wave: a piercing energy crescent. Damage grows with your melee weapon. */
public class SlashWave extends Skill {
    public SlashWave() { super("Slash", "U", 20, 30); }

    @Override
    protected void perform(World world, Player p) {
        double dir = p.isFacingRight() ? 1 : -1;
        int dmg = p.getMeleeDamage() + 2;
        double sx = p.isFacingRight() ? p.getX() + p.getWidth() : p.getX() - 10;
        world.addProjectile(new Projectile(sx, p.getY() + 1, dir * 3.2, 0, 10, 12,
                DamageType.SWORD, dmg, false, true, new Color(150, 230, 255), 45));
        world.getParticles().burst(p.getCenterX() + dir * 8, p.getCenterY(), new Color(150, 230, 255), 8, 1.5);
        world.getParticles().fx("slash", p.getCenterX() + dir * 9, p.getCenterY(), 1.1, !p.isFacingRight());       // the crescent leaves the blade
        world.shake(2);
        GameAudio.play(Cue.SLASH_WAVE);
    }
}

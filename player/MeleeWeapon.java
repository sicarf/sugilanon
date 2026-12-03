package sugilanon.player;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.world.*;
import sugilanon.enemy.*;

import java.awt.Color;
import java.awt.Rectangle;
import java.util.ArrayList;

/** INHERITANCE (2 levels): Weapon -> MeleeWeapon -> Tungkod / PandaySword. Hits refill mana. */
public abstract class MeleeWeapon extends Weapon {
    private static final int MANA_ON_HIT = GameConfig.MANA_ON_HIT;
    private final int reach;

    protected MeleeWeapon(String name, String description, int damage, int cooldown, int reach) {
        super(name, description, DamageType.SWORD, damage, cooldown, -1);
        this.reach = reach;
    }

    /** The sound of this weapon's swing. */
    protected Cue getSwingCue() { return Cue.ITAK_SWING; }

    /** Colour of the light trail of the swing. */
    protected Color getSlashColor() { return new Color(210, 232, 255); }

    @Override
    protected void fire(World world, Player p) {
        int bx = p.isFacingRight() ? (int) p.getX() + p.getWidth() : (int) p.getX() - reach;
        Rectangle box = new Rectangle(bx, (int) p.getY() - 2, reach, p.getHeight() + 4);
        for (Enemy e : new ArrayList<>(world.getEnemies())) {
            if (e.isAlive() && box.intersects(e.getBounds())) {
                e.hit(world, getType(), getDamage() + p.getPowerBonus(), p.getCenterX());
                p.gainMana(MANA_ON_HIT);
                p.getStats().add(StatType.HIT);
            }
        }
        world.getParticles().slash(p.getCenterX() + (p.isFacingRight() ? 3 : -3), p.getCenterY(), p.isFacingRight(), reach + 8, getSlashColor(), 4);        // the light trail starts when the blade comes down
        p.startSlash();
        GameAudio.play(getSwingCue());
    }
}

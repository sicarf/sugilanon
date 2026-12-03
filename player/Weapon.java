package sugilanon.player;

import sugilanon.core.*;
import sugilanon.world.*;

/**
 * ABSTRACTION + TEMPLATE METHOD: use() is final and handles cooldown/ammo.
 * Children only define fire(). A Weapon is also a Reward (INTERFACE).
 */
public abstract class Weapon implements Reward {
    private final String name;
    private final String description;
    private final DamageType type;
    private final int damage;
    private final int cooldownMax;
    private int cooldown;
    private int ammo;           // -1 = unlimited

    protected Weapon(String name, String description, DamageType type, int damage, int cooldownMax, int ammo) {
        this.name = name;
        this.description = description;
        this.type = type;
        this.damage = damage;
        this.cooldownMax = cooldownMax;
        this.ammo = ammo;
    }

    public final boolean use(World world, Player player) {
        if (cooldown > 0 || ammo == 0) return false;
        if (ammo > 0) ammo--;
        cooldown = cooldownMax;
        fire(world, player);
        return true;
    }

    protected abstract void fire(World world, Player player);

    public void tick() { if (cooldown > 0) cooldown--; }

    /** 1 = just used, 0 = ready again (for the cooldown shade on the HUD). */
    public double getCooldownFraction() { return cooldownMax <= 0 ? 0 : Math.min(1.0, cooldown / (double) cooldownMax); }

    @Override public void grantTo(Player player) { player.getInventory().add(this); }
    @Override public String getName() { return name; }
    @Override public String getDescription() { return description; }

    public String getHudName() { return name.split(" ")[0]; }
    public DamageType getType() { return type; }
    public int getDamage() { return damage; }
    public int getAmmo() { return ammo; }
    public void setAmmo(int a) { ammo = a; }
    public String getAmmoLabel() { return ammo < 0 ? "" : " x" + ammo; }
}

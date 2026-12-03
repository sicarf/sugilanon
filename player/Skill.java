package sugilanon.player;

import sugilanon.world.*;

import java.awt.Color;

/** ABSTRACTION + TEMPLATE METHOD: cast() checks mana and cooldown; children define perform(). */
public abstract class Skill {
    private final String name, key;
    private final int manaCost, cooldownMax;
    private int cooldown;

    protected Skill(String name, String key, int manaCost, int cooldownMax) {
        this.name = name;
        this.key = key;
        this.manaCost = manaCost;
        this.cooldownMax = cooldownMax;
    }

    public final boolean cast(World world, Player p) {
        if (cooldown > 0) return false;
        if (!p.spendMana(manaCost)) {
            world.getParticles().text(p.getCenterX(), p.getY() - 6, "No mana", new Color(120, 140, 255));
            cooldown = 20;
            return false;
        }
        cooldown = cooldownMax;
        perform(world, p);
        return true;
    }

    protected abstract void perform(World world, Player p);

    public void tick() { if (cooldown > 0) cooldown--; }

    /** 1 = just used, 0 = ready again (for the cooldown shade on the HUD). */
    public double getCooldownFraction() { return cooldownMax <= 0 ? 0 : Math.min(1.0, cooldown / (double) cooldownMax); }

    public String getName() { return name; }
    public String getKey() { return key; }
    public int getManaCost() { return manaCost; }
}

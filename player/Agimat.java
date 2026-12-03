package sugilanon.player;

/** An agimat (amulet) from the dwende: permanent upgrades. Another kind of Reward. */
public class Agimat implements Reward {
    private final String name, description;
    private final int hpBonus, manaBonus, powerBonus;

    public Agimat(String name, String description, int hpBonus, int manaBonus, int powerBonus) {
        this.name = name;
        this.description = description;
        this.hpBonus = hpBonus;
        this.manaBonus = manaBonus;
        this.powerBonus = powerBonus;
    }

    @Override public String getName() { return name; }
    @Override public String getDescription() { return description; }
    @Override public void grantTo(Player player) { player.applyAgimat(hpBonus, manaBonus, powerBonus); }
}

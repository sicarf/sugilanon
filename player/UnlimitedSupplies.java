package sugilanon.player;

/**
 * REWARD of the last dwende: holy water and bawang (garlic) that never run out. It implements the Reward interface like every other gift,
 * so the dwende hands it over without knowing what it is. Ammo -1 means unlimited (see Weapon).
 */
public class UnlimitedSupplies implements Reward {
    @Override public String getName() { return "Walang Hanggang Suplay"; }
    @Override public String getDescription() { return "Holy water [1] and bawang [2] now never run out!"; }

    @Override
    public void grantTo(Player player) {
        HolyWater water = new HolyWater();
        water.setAmmo(-1);
        player.getInventory().add(water);
        Garlic garlic = new Garlic();
        garlic.setAmmo(-1);
        player.getInventory().add(garlic);
    }
}

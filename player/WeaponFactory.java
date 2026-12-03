package sugilanon.player;

/** FACTORY: which reward does the dwende of each level give? */
public final class WeaponFactory {
    private WeaponFactory() { }

    public static Weapon rewardForLevel(int level) {
        switch (level) {
            case 1:  return new HolyWater();
            case 2:  return new Garlic();
            default: return new PandaySword();
        }
    }
}

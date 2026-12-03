package sugilanon.player;

/** FACTORY: which item does the dwende of each level give? */
public final class RewardFactory {
    private RewardFactory() { }

    public static Reward forLevel(int level) {
        switch (level) {
            case 0:  return new HolyWater();
            case 1:  return new Garlic();
            case 2:  return new PandaySword();
            case 3:  return new Agimat("Agimat ng Mana", "+20 max mana. Cast more skills!", 0, 20, 0);
            case 4:  return new Agimat("Agimat ng Buhay", "+2 max HP. You feel sturdier!", 2, 0, 0);
            default: return new UnlimitedSupplies();                               // the last dwende: holy water and bawang that never run out
        }
    }
}

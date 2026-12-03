package sugilanon.player;

/** INTERFACE: anything a dwende can hand to Bokbok (a weapon, an agimat...). */
public interface Reward {
    public String getName();
    public String getDescription();
    public void grantTo(Player player);
}

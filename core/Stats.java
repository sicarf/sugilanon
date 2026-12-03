package sugilanon.core;

import java.util.EnumMap;
import java.util.Map;

/** ENCAPSULATION: private counters, read through get(). */
public class Stats {
    private final Map<StatType, Integer> counts = new EnumMap<>(StatType.class);
    private double moved;

    public void add(StatType t) { counts.merge(t, 1, Integer::sum); }
    public int get(StatType t) { return counts.getOrDefault(t, 0); }
    public void addMoved(double d) { moved += d; }
    public double getMoved() { return moved; }
}

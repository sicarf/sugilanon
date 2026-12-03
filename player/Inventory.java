package sugilanon.player;

import sugilanon.core.*;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

/** DATA STRUCTURE: EnumMap (DamageType -> Weapon). O(1) lookup by weapon type. */
public class Inventory {
    private final Map<DamageType, Weapon> items = new EnumMap<>(DamageType.class);

    public void add(Weapon w) { items.put(w.getType(), w); }
    public Weapon get(DamageType t) { return items.get(t); }
    public boolean has(DamageType t) { return items.containsKey(t); }
    public Collection<Weapon> all() { return items.values(); }

    public void tick() {
        for (Weapon w : items.values()) w.tick();
    }
}

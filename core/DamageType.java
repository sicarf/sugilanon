package sugilanon.core;

/** The kinds of damage Bokbok can deal. Each one is tied to a keyboard key. */
public enum DamageType {
    SWORD("J"), HOLY_WATER("1"), GARLIC("2");

    private final String key;

    DamageType(String key) { this.key = key; }

    public String getKey() { return key; }
}

package sugilanon.core;

import java.util.Arrays;

/** ALGORITHM: binary search over a sorted table of cumulative XP to find the player's level. */
public final class XpTable {
    private static final int[] CUMULATIVE = { 0, 20, 50, 90, 140, 200, 270, 350, 440, 540 };

    private XpTable() { }

    public static int getMaxLevel() { return CUMULATIVE.length; }

    /** XP needed to reach the given level (clamped). */
    public static int xpFor(int level) {
        int i = Math.max(1, Math.min(level, CUMULATIVE.length)) - 1;
        return CUMULATIVE[i];
    }

    public static int levelFor(int totalXp) {
        int idx = Arrays.binarySearch(CUMULATIVE, totalXp);
        if (idx < 0) idx = -idx - 2;
        return Math.min(idx + 1, CUMULATIVE.length);
    }
}

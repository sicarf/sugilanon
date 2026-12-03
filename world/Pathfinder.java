package sugilanon.world;

import java.util.List;

/**
 * ABSTRACTION + STRATEGY PATTERN:
 * "Find me a route from tile A to tile B."
 *
 * The enemies ask this interface instead of doing the search themselves, so the
 * search algorithm can be swapped without touching a single creature:
 *
 *     AStarPathfinder  - fast, uses a heuristic (what the game uses)
 *     (a BFS or Dijkstra version could be added by implementing this interface; no other class has to change)
 *
 * The game only ever calls this interface, which is what makes it a Strategy.
 */
public interface Pathfinder {

    /**
     * @param level      the tile grid to search (Level.isSolid is the map)
     * @param startCol   column of the creature
     * @param startRow   row of the creature's FEET
     * @param targetCol  column of the target
     * @param targetRow  row of the target
     * @param needsGround true for walkers (only standable tiles), false for flyers
     * @return the tiles to walk through, EXCLUDING the start tile, in order.
     *         Empty list if start == target. {@code null} if there is no route.
     */
    public List<int[]> findPath(Level level, int startCol, int startRow,
                         int targetCol, int targetRow, boolean needsGround);
}

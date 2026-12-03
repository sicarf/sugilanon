package sugilanon.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

/**
 * ALGORITHM: A* (A-star) graph search over the level's tile grid.
 *
 * THE IDEA
 * --------
 * The map is already a graph: every tile is a node, every 4-neighbour is an edge
 * with cost 1. A* finds the cheapest route from the creature to Bokbok:
 *
 *     f(n) = g(n) + h(n)
 *     g(n) = real cost so far (number of tiles walked)
 *     h(n) = Manhattan distance to the goal - a GUESS of the remaining cost
 *
 * Because h never overestimates (you can never walk fewer tiles than straight-line
 * distance), it is "admissible": A* is guaranteed to return a shortest path,
 * while exploring far fewer tiles than Dijkstra/BFS would.
 *
 * DATA STRUCTURES
 * ---------------
 *  - PriorityQueue<Node>  the "open set": always expands the most promising tile
 *                         first. THIS is where a heap is genuinely required.
 *  - int[] gScore         cost so far, indexed by row*cols+col (O(1), no objects)
 *  - int[] cameFrom       the parent of each visited tile -> used to rebuild the path
 *  - int[] stamp          a "generation" mark per tile. Instead of clearing the whole
 *                         array before every search (O(cols*rows) every time), we bump
 *                         a counter and treat any stale stamp as "not visited".
 *                         This is the difference between "knows A*" and "shipped A*".
 *  - boolean[] closed     (also generation-stamped) tiles we are done with
 *
 * COMPLEXITY: O(E log V) with a binary heap, where V = tiles and E = ~2V edges.
 * On this game's maps (about 66 x 10 = 660 tiles) a full search is a fraction of a
 * millisecond, and each creature only re-searches every ~20 frames.
 */
public final class AStarPathfinder implements Pathfinder {

    private static final int[] DC = { 1, -1, 0, 0 };   // 4-neighbourhood
    private static final int[] DR = { 0, 0, 1, -1 };

    /** One entry of the open set. Small and immutable so the heap can't corrupt it. */
    private static final class Node implements Comparable<Node> {
        final int index;        // row * cols + col
        final int col, row;
        final int f;            // g + h

        Node(int index, int col, int row, int f) {
            this.index = index;
            this.col = col;
            this.row = row;
            this.f = f;
        }

        @Override
        public int compareTo(Node other) {          // lowest f first
            return Integer.compare(f, other.f);
        }
    }

    // Reused between searches - nothing is allocated per call except the open set.
    private int cols, rows;
    private int[] gScore = new int[0];
    private int[] cameFrom = new int[0];
    private int[] openStamp = new int[0];     // which search wrote this gScore / cameFrom
    private int[] closedStamp = new int[0];   // which search finished this tile
    private int generation;

    @Override
    public List<int[]> findPath(Level level, int startCol, int startRow,
                                int targetCol, int targetRow, boolean needsGround) {
        cols = Math.max(1, level.getWidthPx() / Level.TILE);
        rows = Math.max(1, level.getHeightPx() / Level.TILE);
        ensureCapacity(cols * rows);

        startCol = clamp(startCol, 0, cols - 1);
        startRow = clamp(startRow, 0, rows - 1);
        targetCol = clamp(targetCol, 0, cols - 1);
        targetRow = clamp(targetRow, 0, rows - 1);

        // Bokbok may be standing in a spot we cannot occupy (mid-jump, 1-tile gap).
        // Then aim for the closest tile next to him that we CAN occupy.
        if (!walkable(level, targetCol, targetRow, needsGround)) {
            int[] alt = nearestWalkable(level, targetCol, targetRow, needsGround);
            if (alt == null) return null;                 // nowhere to go
            targetCol = alt[0];
            targetRow = alt[1];
        }
        if (!walkable(level, startCol, startRow, needsGround)) {
            int[] alt = nearestWalkable(level, startCol, startRow, needsGround);
            if (alt == null) return null;
            startCol = alt[0];
            startRow = alt[1];
        }

        int start = startRow * cols + startCol;
        int goal = targetRow * cols + targetCol;
        if (start == goal) return new ArrayList<>(0);

        generation++;
        PriorityQueue<Node> open = new PriorityQueue<>();
        markOpen(start, 0, -1);
        open.add(new Node(start, startCol, startRow, heuristic(startCol, startRow, targetCol, targetRow)));

        int expansions = 0;
        int maxExpansions = cols * rows;                  // can never expand more than the map

        while (!open.isEmpty() && expansions++ < maxExpansions) {
            Node current = open.poll();
            if (closedStamp[current.index] == generation) continue;   // stale duplicate
            closedStamp[current.index] = generation;

            if (current.index == goal) return rebuild(goal, start);

            for (int k = 0; k < 4; k++) {
                int nc = current.col + DC[k];
                int nr = current.row + DR[k];
                if (!walkable(level, nc, nr, needsGround)) continue;

                int ni = nr * cols + nc;
                if (closedStamp[ni] == generation) continue;

                int tentativeG = g(current.index) + 1;
                if (openStamp[ni] != generation || tentativeG < gScore[ni]) {
                    markOpen(ni, tentativeG, current.index);
                    open.add(new Node(ni, nc, nr, tentativeG + heuristic(nc, nr, targetCol, targetRow)));
                }
            }
        }
        return null;                                       // no route
    }

    // ------------------------------------------------------------------ helpers

    /** Can a creature occupy this tile? Flyers: any empty tile. Walkers: only where
     *  there is floor directly below, so the path never asks them to fly upward. */
    private boolean walkable(Level level, int col, int row, boolean needsGround) {
        if (col < 0 || col >= cols || row < 0 || row >= rows) return false;
        if (level.isSolid(col, row)) return false;
        if (!needsGround) return true;
        return level.isSolid(col, row + 1);
    }

    /** Spiral outwards for the closest tile a creature can actually stand in. */
    private int[] nearestWalkable(Level level, int col, int row, boolean needsGround) {
        for (int radius = 1; radius <= 3; radius++) {
            for (int dc = -radius; dc <= radius; dc++) {
                for (int dr = -radius; dr <= radius; dr++) {
                    if (Math.abs(dc) != radius && Math.abs(dr) != radius) continue;   // ring only
                    if (walkable(level, col + dc, row + dr, needsGround)) {
                        return new int[] { col + dc, row + dr };
                    }
                }
            }
        }
        return null;
    }

    /** Manhattan distance: admissible on a 4-connected grid with unit costs. */
    private int heuristic(int col, int row, int targetCol, int targetRow) {
        return Math.abs(col - targetCol) + Math.abs(row - targetRow);
    }

    private int g(int index) {
        return openStamp[index] == generation ? gScore[index] : Integer.MAX_VALUE / 2;
    }

    private void markOpen(int index, int cost, int parent) {
        openStamp[index] = generation;
        gScore[index] = cost;
        cameFrom[index] = parent;
    }

    /** Walk the parents backwards from the goal, then reverse into walking order. */
    private List<int[]> rebuild(int goal, int start) {
        List<int[]> reversed = new ArrayList<>();
        int node = goal;
        while (node != start && node >= 0) {
            reversed.add(new int[] { node % cols, node / cols });
            int parent = cameFrom[node];
            if (parent == node) break;                     // safety
            node = parent;
        }
        Collections.reverse(reversed);                     // A* found it backwards
        return reversed;
    }

    private void ensureCapacity(int tiles) {
        if (gScore.length >= tiles) return;
        gScore = new int[tiles];
        cameFrom = new int[tiles];
        openStamp = new int[tiles];
        closedStamp = new int[tiles];
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}

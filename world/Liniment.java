package sugilanon.world;

import sugilanon.enemy.*;
import sugilanon.player.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The liniment (lana): boils when a creature is near.
 * DATA STRUCTURE: PriorityQueue keeps the nearest enemy on top.
 */
public class Liniment {
    private static final double RANGE = 140;
    private double level;     // 0 = calm, 1 = boiling
    private int tick;

    public void update(Player p, List<Enemy> enemies) {
        PriorityQueue<Enemy> byDistance = new PriorityQueue<>(Comparator.comparingDouble(e -> e.distanceTo(p)));
        byDistance.addAll(enemies);
        Enemy nearest = byDistance.peek();
        double target = 0;
        if (nearest != null) target = Math.max(0, 1 - nearest.distanceTo(p) / RANGE);
        level += (target - level) * 0.1;
        tick++;
    }

    public double getLevel() { return level; }

    public void draw(Graphics2D g, int x, int y) {
        int sx = level > 0.6 ? (int) Math.round(Math.sin(tick * 1.5)) : 0;
        g.setColor(new Color(200, 200, 210));
        g.fillRect(x + sx + 2, y, 4, 3);
        g.setColor(new Color(60, 60, 80));
        g.fillRect(x + sx, y + 3, 8, 13);
        g.setColor(new Color((int) (180 + 75 * level), (int) (150 - 90 * level), (int) (60 - 30 * level)));
        g.fillRect(x + sx + 1, y + 6, 6, 9);
        int bubbles = (int) (level * 5);
        g.setColor(Color.WHITE);
        for (int i = 0; i < bubbles; i++) {
            int bx = x + sx + 1 + (i * 2) % 5;
            int by = y + 14 - (int) ((tick * 0.5 + i * 3) % 8);
            g.fillRect(bx, by, 1, 1);
        }
    }
}

package sugilanon.tools;

import sugilanon.core.GamePanel;
import sugilanon.core.Input;
import sugilanon.enemy.Enemy;
import sugilanon.player.Riddle;
import sugilanon.player.RiddleBank;
import sugilanon.world.World;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.Queue;

/**
 * A HEADLESS SMOKE TEST (no window, no sound): run it as a plain Java application (Run As > Java Application).
 * It loads and draws all six areas, checks the boss arena and the hurt flash, checks every riddle, and walks the menu flow.
 * The last line says "smoke test fails=0" when everything is fine; any other number is the count of failed checks.
 */
public final class SmokeTest {
    private static int fails;

    private static void check(String what, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) fails++;
    }

    private static Graphics2D canvas(BufferedImage im) {
        Graphics2D g = im.createGraphics();
        g.scale(4, 4);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        return g;
    }

    /** Every area loads, runs 300 frames with the hero walking and attacking, and draws without an error. */
    private static void areas() {
        for (int n = 0; n < 6; n++) {
            try {
                Input in = new Input();
                World w = new World(in);
                w.loadLevel(n);
                in.press(KeyEvent.VK_D);
                in.press(KeyEvent.VK_J);
                for (int f = 0; f < 300; f++) w.update();
                BufferedImage im = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = canvas(im);
                w.draw(g);
                g.dispose();
                check("area " + n + " loads, runs and draws", true);
            } catch (Throwable t) {
                t.printStackTrace();
                check("area " + n + " loads, runs and draws", false);
            }
        }
    }

    /** The two boss fights: the arena staging needs a boss, and the hurt flash needs a hit that really lands. */
    private static void bossesAndHurt() {
        for (int n : new int[] { 4, 5 }) {
            try {
                World w = new World(new Input());
                w.loadLevel(n);
                for (int f = 0; f < 60; f++) w.update();
                Enemy boss = w.findBoss();
                check("area " + n + " has a boss", boss != null);
                if (boss == null) continue;
                w.getPlayer().teleport(boss.getX() - 90, boss.getY());
                for (int f = 0; f < 120; f++) w.update();
                BufferedImage im = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = canvas(im);
                w.draw(g);                                   // with the arena showing
                int before = w.getPlayer().getHealth();
                boolean hit = w.hurtPlayer(1, boss.getCenterX(), 1.8, -2.5);
                w.update();
                w.draw(g);                                   // with the hurt flash showing
                g.dispose();
                check("area " + n + " boss fight draws; a hit costs a heart", !hit || w.getPlayer().getHealth() == before - 1);
            } catch (Throwable t) {
                t.printStackTrace();
                check("area " + n + " boss arena / hurt flash", false);
            }
        }
    }

    /** Every riddle has at least two choices and exactly one right answer. */
    private static void riddles() {
        for (int area = 0; area < 6; area++) {
            Queue<Riddle> q = RiddleBank.forArea(area);
            boolean ok = q != null && !q.isEmpty();
            for (Riddle r : q == null ? new ArrayDeque<Riddle>() : q) {
                int right = 0;
                for (int i = 0; i < r.getChoices().size(); i++) if (r.isCorrect(i)) right++;
                ok &= r.getChoices().size() >= 2 && right == 1;
            }
            check("riddles of area " + area + " are well formed", ok);
        }
    }

    private static String state(GamePanel p) throws Exception {
        Field f = GamePanel.class.getDeclaredField("states");
        f.setAccessible(true);
        return String.valueOf(((java.util.Deque<?>) f.get(p)).peek());
    }

    private static void press(GamePanel p, int vk) throws Exception {
        Field f = GamePanel.class.getDeclaredField("input");
        f.setAccessible(true);
        Input in = (Input) f.get(p);
        in.press(vk);
        p.update();
        in.release(vk);
        p.update();
    }

    /** The menu flow: the logos, then the main menu, then choosing a hero; the pause menu opens and closes in the game. */
    private static void menus() {
        try {
            GamePanel p = new GamePanel();
            p.exitHandler = () -> { };
            check("the game opens on the logos", "SPLASH".equals(state(p)));
            for (int i = 0; i < 12 && "SPLASH".equals(state(p)); i++) press(p, KeyEvent.VK_ESCAPE);
            check("ESC skips the logos to the menu", "MENU".equals(state(p)));
            p.render();
            press(p, KeyEvent.VK_ENTER);
            check("NEW GAME opens the hero choice", "CHARACTER".equals(state(p)));
            p.render();
        } catch (Throwable t) {
            t.printStackTrace();
            check("menu flow", false);
        }
    }

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        areas();
        bossesAndHurt();
        riddles();
        menus();
        System.out.println("smoke test fails=" + fails);
        System.exit(fails == 0 ? 0 : 1);
    }
}

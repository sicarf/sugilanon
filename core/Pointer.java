package sugilanon.core;

import sugilanon.audio.Cue;
import sugilanon.audio.GameAudio;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * THE MOUSE. Every screen, while it draws itself, says where its clickable things are ("hotspots", in game units 0..320 x 0..180).
 * The mouse listener only records where the cursor is and when a button was pressed; the game loop then answers them against the hotspots
 * of the last drawn frame (so everything happens on the game thread, in order). A hotspot can react to hovering (the menu highlight
 * follows the cursor) and to a click (it presses the same key the keyboard would, so mouse and keyboard always do exactly the same thing).
 * Spots drawn earlier win over later ones; the full-screen "click anywhere" spots are added last.
 */
public final class Pointer {
    private static final class Hot { double x, y, w, h; Runnable hover, click; java.util.function.DoubleConsumer clickX, drag; boolean fallback; }

    private static final List<Hot> building = new ArrayList<>();
    private static volatile List<Hot> active = new ArrayList<>();
    private static volatile Input keys;
    private static volatile double mx = -1, my = -1;
    private static volatile boolean moved;
    private static volatile int pendingClick;                 // 0 = none, else the mouse button number
    private static volatile boolean overSpot, dragging;

    private Pointer() { }

    public static void use(Input in) { keys = in; }

    // ------------------------------------------------------------------ the screens register their spots while drawing
    public static synchronized void begin() { building.clear(); }
    public static synchronized void end() { active = new ArrayList<>(building); }

    public static synchronized void hot(double x, double y, double w, double h, Runnable hover, Runnable click) {
        Hot s = new Hot(); s.x = x; s.y = y; s.w = w; s.h = h; s.hover = hover; s.click = click;
        building.add(s);
    }

    /** A menu entry: hovering moves the menu highlight there (with the move sound), clicking chooses it like ENTER. */
    public static void menuItem(sugilanon.menu.Menu m, int i, double x, double y, double w, double h) {
        hot(x, y, w, h, () -> { if (m.getSelected() != i) { m.setSelected(i); GameAudio.play(Cue.UI_MOVE); } }, () -> { m.setSelected(i); press(KeyEvent.VK_ENTER); });
    }

    /** A slider: hovering highlights the row; a click or a drag over it calls set with the cursor's x. */
    public static synchronized void slider(double x, double y, double w, double h, Runnable hover, java.util.function.DoubleConsumer set) {
        Hot s = new Hot(); s.x = x; s.y = y; s.w = w; s.h = h; s.hover = hover; s.clickX = set; s.drag = set;
        building.add(s);
    }

    /** A button that presses a key when clicked. */
    public static void key(double x, double y, double w, double h, int vk) { hot(x, y, w, h, () -> { }, () -> press(vk)); }

    /** The whole screen is a button (continue, skip ...). Register it LAST. */
    public static synchronized void anywhere(int vk) {
        Hot s = new Hot(); s.x = 0; s.y = 0; s.w = 320; s.h = 180; s.click = () -> press(vk); s.fallback = true;
        building.add(s);
    }

    public static void press(int vk) {
        Input in = keys;
        if (in != null) { in.press(vk); in.release(vk); }
    }

    // ------------------------------------------------------------------ the mouse listener (any thread) records...
    public static void moved(double ux, double uy) { mx = ux; my = uy; moved = true; }
    public static void dragged(double ux, double uy) { mx = ux; my = uy; moved = true; dragging = true; }
    public static void released() { dragging = false; }
    public static void clicked(double ux, double uy, int button) { mx = ux; my = uy; moved = true; pendingClick = button; }

    private static Hot at(double x, double y) {
        for (Hot s : active) if (x >= s.x && x < s.x + s.w && y >= s.y && y < s.y + s.h) return s;
        return null;
    }

    /** ...and the game loop answers once per frame. Returns the mouse button of a click that no hotspot took (0 if none). */
    public static int process() {
        Hot over = moved ? at(mx, my) : null;
        if (moved) { overSpot = over != null && !over.fallback; if (over != null && over.hover != null) over.hover.run(); if (dragging && over != null && over.drag != null) over.drag.accept(mx); moved = false; }
        int b = pendingClick;
        if (b == 0) return 0;
        pendingClick = 0;
        Hot s = at(mx, my);
        if (s != null && s.clickX != null && b == 1) { s.clickX.accept(mx); dragging = true; return 0; }
        if (s != null && s.click != null && !(s.fallback && b != 1)) { s.click.run(); return 0; }
        return b;
    }

    /** True while the cursor is over something clickable (the panel shows a hand). */
    public static boolean overSpot() { return overSpot; }
}

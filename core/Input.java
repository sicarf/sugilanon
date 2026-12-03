package sugilanon.core;

/** Keyboard state. "down" = held, "pressed" = a fresh press that can be consumed once. */
public class Input {
    private final boolean[] down = new boolean[512];
    private final boolean[] pressed = new boolean[512];

    public synchronized void press(int code) {
        if (code < 0 || code >= 512) return;
        if (!down[code]) pressed[code] = true;
        down[code] = true;
    }

    public synchronized void release(int code) {
        if (code < 0 || code >= 512) return;
        down[code] = false;
    }

    public synchronized boolean isDown(int code) {
        return code >= 0 && code < 512 && down[code];
    }

    /** Returns true once per key press. */
    public synchronized boolean consume(int code) {
        if (code < 0 || code >= 512) return false;
        boolean p = pressed[code];
        pressed[code] = false;
        return p;
    }

    public synchronized void clearPressed() {
        java.util.Arrays.fill(pressed, false);
    }
}

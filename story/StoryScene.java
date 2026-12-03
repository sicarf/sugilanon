package sugilanon.story;

import sugilanon.core.*;

import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

/**
 * FACADE: the one object the game talks to for a conversation. It joins the three parts (the session = the logic, the view = the
 * drawing, the keys = the input), so GamePanel needs just two calls: update() and draw().
 */
public final class StoryScene {
    private static final int CLOSE_FRAMES = 18;

    private final DialogueSession session;
    private final DialogueView view = new DialogueView();
    private int closing;

    public StoryScene(DialogueSession session) { this.session = session; }

    /** Reads the keys and moves the conversation on. Returns true once the scene has fully faded away. */
    public boolean update(Input in) {
        if (!session.isFinished()) {
            if (in.consume(KeyEvent.VK_ENTER) | in.consume(KeyEvent.VK_SPACE) | in.consume(KeyEvent.VK_E)) session.confirm();
            if (in.consume(KeyEvent.VK_UP) | in.consume(KeyEvent.VK_W)) session.move(-1);
            if (in.consume(KeyEvent.VK_DOWN) | in.consume(KeyEvent.VK_S)) session.move(1);
            for (int i = 0; i < 4; i++) if (in.consume(KeyEvent.VK_1 + i)) session.choose(i);
            if (in.consume(KeyEvent.VK_ESCAPE)) session.leave();
        } else {
            in.clearPressed();
        }
        session.update();
        view.update(session, session.isFinished());
        if (session.isFinished()) closing++;
        return closing > CLOSE_FRAMES;
    }

    public void draw(Graphics2D g, long tick) { view.draw(g, session, tick); }

    /** The conversation logic (read-only use: tests and the HUD). */
    public DialogueSession getSession() { return session; }
}

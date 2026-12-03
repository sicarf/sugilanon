package sugilanon.story;

/**
 * COMMAND PATTERN: a hidden step that does something (gives a reward, plays a sound) and moves straight on.
 * The action is a Runnable passed in, so the node knows nothing about rewards or the world.
 */
public final class ActionNode extends DialogueNode {
    private final Runnable action;

    public ActionNode(Runnable action) { this.action = action; }

    @Override
    public void enter(DialogueSession session) {
        action.run();
        session.next();                                    // invisible: continue at once
    }
}

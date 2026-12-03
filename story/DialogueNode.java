package sugilanon.story;

/**
 * ABSTRACTION + POLYMORPHISM: one step of a conversation. The session does not care what KIND of step it is: it just calls
 * enter() and each child (a spoken line, a question, a hidden action) does its own thing. New kinds of steps can be added
 * without touching the session at all (open/closed principle).
 */
public abstract class DialogueNode {
    /** Called when the conversation arrives at this step. */
    public abstract void enter(DialogueSession session);
}

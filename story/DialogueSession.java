package sugilanon.story;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.player.*;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * THE CONVERSATION ENGINE. A small state machine that walks through a script of DialogueNodes.
 *
 * DATA STRUCTURES
 *   - script  : Deque used as a QUEUE (FIFO). The steps still to come. Nodes can also be pushed on the FRONT (addFirst) so that
 *               "what happens after a right answer" is inserted right where the story is.
 *   - backlog : Deque used as a STACK (LIFO). The lines already spoken; peek() gives the one before the current line.
 * OOP
 *   - Encapsulation: all state is private; the view reads it through getters and the player changes it through three methods
 *     (confirm, move, choose). Polymorphism: script nodes are driven through the abstract DialogueNode.
 */
public final class DialogueSession {
    private static final double SPEED = 1.15;                      // letters per game frame

    private final Speaker partner;                                 // who the hero is talking to (shown on the left)
    private final Deque<DialogueNode> script = new ArrayDeque<>();
    private final Deque<LineNode> backlog = new ArrayDeque<>();
    private final List<DialogueNode> farewell = new ArrayList<>();
    private DialogueNode current;
    private Speaker speaker;
    private Mood mood = Mood.NEUTRAL;
    private String fullText = "", previousText = "";
    private double shown;
    private int pause, moodAge, selected, wrongShake, blipTick;
    private boolean finished, leaving;

    public DialogueSession(Speaker partner, List<DialogueNode> nodes) {
        this.partner = partner;
        this.speaker = partner;
        script.addAll(nodes);
        next();
    }

    // ------------------------------------------------------------ the story moves
    /** Goes to the next step of the script (or ends the conversation). */
    void next() {
        current = script.poll();
        if (current == null) { finished = true; EventBus.get().publish(EventBus.GameEvent.DIALOGUE_FINISHED); return; }
        current.enter(this);
    }

    /** Puts steps at the FRONT of the script, in order (so they happen before everything that was already planned). */
    public void insertNext(List<DialogueNode> nodes) {
        List<DialogueNode> reversed = new ArrayList<>(nodes);
        Collections.reverse(reversed);
        for (DialogueNode n : reversed) script.addFirst(n);
    }

    /** What the hero says if he walks away before the end. */
    public void setFarewell(List<DialogueNode> nodes) { farewell.clear(); farewell.addAll(nodes); }

    void showLine(LineNode n) {
        LineNode last = backlog.peek();                           // STACK: the sentence before this one
        previousText = last == null ? "" : last.getSpeaker().displayName() + ": " + last.getText();
        backlog.push(n);
        begin(n.getSpeaker(), n.getMood(), n.getText());
    }

    void showChoice(ChoiceNode c) {
        LineNode last = backlog.peek();
        previousText = last == null ? "" : last.getSpeaker().displayName() + ": " + last.getText();
        selected = 0;
        begin(c.getSpeaker(), c.getMood(), c.getQuiz().current().getQuestion());
    }

    private void begin(Speaker s, Mood m, String text) {
        speaker = s; mood = m; moodAge = 0; fullText = text; shown = 0; pause = 0;
    }

    // ------------------------------------------------------------ every game frame
    public void update() {
        moodAge++;
        if (wrongShake > 0) wrongShake--;
        if (!isTyping()) return;
        if (pause > 0) { pause--; return; }
        double before = shown;
        shown = Math.min(fullText.length(), shown + SPEED);
        for (int i = (int) before; i < (int) shown && i < fullText.length(); i++) {
            char ch = fullText.charAt(i);
            if (ch == '.' || ch == '!' || ch == '?') pause = 9;               // a small breath at the end of a sentence
            else if (ch == ',' || ch == ':' || ch == '-') pause = 4;
            if (ch != ' ' && ++blipTick % 3 == 0) GameAudio.play(Cue.DIALOGUE_BLIP);
        }
    }

    // ------------------------------------------------------------ the player acts
    /** ENTER / SPACE: finish the letters first, then go on (or pick the highlighted answer). */
    public void confirm() {
        if (finished) return;
        if (isTyping()) { shown = fullText.length(); return; }
        if (current instanceof ChoiceNode) choose(selected);
        else next();
    }

    /** UP / DOWN: moves the highlight over the answers (wraps around). */
    public void move(int delta) {
        if (!(current instanceof ChoiceNode) || isTyping()) return;
        int n = getChoices().size();
        selected = Math.floorMod(selected + delta, n);
        GameAudio.play(Cue.UI_MOVE);
    }

    /** Picks answer number i (0-3). */
    public void choose(int i) {
        if (!(current instanceof ChoiceNode) || isTyping() || i < 0 || i >= getChoices().size()) return;
        ChoiceNode c = (ChoiceNode) current;
        selected = i;
        int before = script.size();
        c.answer(this, i);                                                      // the node queues what comes next (right / wrong)
        if (script.size() > before) {                                           // (a wrong answer shakes the box)
            if (mood != Mood.HAPPY && peekIsAngry()) wrongShake = 22;
        }
        next();
    }

    private boolean peekIsAngry() {
        DialogueNode n = script.peek();
        return n instanceof LineNode && ((LineNode) n).getMood() == Mood.ANGRY;
    }

    /** ESC: say goodbye and end. */
    public void leave() {
        if (finished) return;
        if (leaving || farewell.isEmpty()) { script.clear(); current = null; finished = true; EventBus.get().publish(EventBus.GameEvent.DIALOGUE_FINISHED); return; }
        leaving = true;
        script.clear();
        script.addAll(farewell);
        next();
    }

    // ------------------------------------------------------------ what the view needs to know (read only)
    public boolean isFinished() { return finished; }
    public boolean isTyping() { return shown < fullText.length(); }
    public boolean isChoice() { return current instanceof ChoiceNode && !finished; }
    public Speaker getPartner() { return partner; }
    public Speaker getSpeaker() { return speaker; }
    public Mood getMood() { return mood; }
    public int getMoodAge() { return moodAge; }
    public String getFullText() { return fullText; }
    public String getVisibleText() { return fullText.substring(0, Math.min(fullText.length(), (int) shown)); }
    public String getPreviousText() { return previousText; }
    public int getSelected() { return selected; }
    public int getWrongShake() { return wrongShake; }
    public List<String> getChoices() { return isChoice() ? ((ChoiceNode) current).getQuiz().current().getChoices() : Collections.emptyList(); }
}

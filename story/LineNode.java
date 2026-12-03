package sugilanon.story;

/** INHERITANCE: a sentence said by someone, shown letter by letter. Immutable (fields are final = encapsulation). */
public final class LineNode extends DialogueNode {
    private final Speaker speaker;
    private final Mood mood;
    private final String text;

    public LineNode(Speaker speaker, Mood mood, String text) { this.speaker = speaker; this.mood = mood; this.text = text; }
    public LineNode(Speaker speaker, String text) { this(speaker, Mood.NEUTRAL, text); }

    public Speaker getSpeaker() { return speaker; }
    public Mood getMood() { return mood; }
    public String getText() { return text; }

    @Override public void enter(DialogueSession session) { session.showLine(this); }
}

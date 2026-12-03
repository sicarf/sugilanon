package sugilanon.story;

/** How a speaker feels while a line is said. The picture of the speaker changes with it. */
public enum Mood {
    NEUTRAL("idle"), HAPPY("happy"), ANGRY("angry");

    private final String clip;
    Mood(String clip) { this.clip = clip; }
    /** Name of the animation clip that shows this mood. */
    public String getClip() { return clip; }
}

package sugilanon.story;

import sugilanon.core.*;

import java.awt.Color;

/**
 * ENCAPSULATION + ENUM: everything about one voice of the story in one place: the name shown on the plate, its colour and
 * the name of its picture sheet. The hero is special: its name is whichever hero the player chose (Bokbok or Apol).
 */
public enum Speaker {
    DWENDE("Dwende", new Color(255, 214, 120), "Duwende"),
    LOLA("Lola", new Color(255, 170, 190), "Lola"),
    TIKBALANG("Tikbalang", new Color(255, 150, 60), "TikbalangBlack"),
    KAPRE("Kapre", new Color(235, 70, 55), "Kapre"),
    HERO("", new Color(140, 210, 255), null);

    private final String name;
    private final Color color;
    private final String sheet;

    Speaker(String name, Color color, String sheet) { this.name = name; this.color = color; this.sheet = sheet; }

    public String displayName() { return this == HERO ? GameSettings.getGender().getLabel() : name; }
    /** The animation that shows a mood. The two bosses have no "angry" clip, so their attack pose is used. */
    public String clipFor(Mood mood) {
        if (this == TIKBALANG || this == KAPRE) return mood == Mood.ANGRY ? "attack" : "idle";
        return mood.getClip();
    }
    public Color getColor() { return color; }
    /** Name of the creature sheet with this speaker's pictures (null for the hero, who has his own sheet). */
    public String getSheet() { return sheet; }
}

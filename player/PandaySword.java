package sugilanon.player;

import sugilanon.audio.*;
/** Espada ni Panday: the holy sword. Glows blue, hits much harder than the stick and teaches the Blade Slam. */
public class PandaySword extends MeleeWeapon {
    @Override protected java.awt.Color getSlashColor() { return new java.awt.Color(110, 195, 255); }   // holy blue light

    @Override protected sugilanon.audio.Cue getSwingCue() { return sugilanon.audio.Cue.PANDAY_SWING; }       // a ringing blade

    public PandaySword() {
        super("Espada ni Panday", "The holy blade [J] hits twice as hard. Press 4 for the Blade Slam!", 6, 14, 30);
    }

    /** POLYMORPHISM: this reward is a weapon AND a lesson - it also gives its owner a new skill. */
    @Override public void grantTo(Player player) {
        super.grantTo(player);
        player.learn(new PandaySlam());
    }
}

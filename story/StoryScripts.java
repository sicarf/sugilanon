package sugilanon.story;

import sugilanon.audio.*;
import sugilanon.core.*;
import sugilanon.entity.*;
import sugilanon.player.*;
import sugilanon.world.*;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * FACTORY + BUILDER: turns game facts (which area, which dwende, what reward) into a script of DialogueNodes.
 * All the words of the story live here, so a writer can change the story without touching any engine code.
 */
public final class StoryScripts {
    private static final String[] GREETINGS = {
        "Magandang gabi, bata! You found me up here on the ledge. Not many do.",
        "Psst! Up in the canopy, bata. You climb well. The forest likes you.",
        "Down here in the trench, away from the crystals. Clever of you to find me.",
        "Hush, bata. The dead do not like noise. I hide on the crypt roof where they cannot reach.",
        "Quick, before the Lord notices me! I will be brief.",
        "This is the last night. The Kapre waits beyond. Take my gift and end it."
    };

    private StoryScripts() { }

    private static String hero() { return Speaker.HERO.displayName(); }

    /** Cuts a long text into sentences that fit one dialogue box each. */
    private static List<String> sentences(String text, int maxLen) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String part : text.split("(?<=[.!?])\\s+")) {
            if (cur.length() > 0 && cur.length() + part.length() + 1 > maxLen) { out.add(cur.toString()); cur.setLength(0); }
            if (cur.length() > 0) cur.append(' ');
            cur.append(part);
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    // ================================================================== talking with the dwende
    public static StoryScene dwendeTalk(World world, boolean firstTime) {
        Dwende dw = world.getDwende();
        Player player = world.getPlayer();
        int lv = Math.max(0, Math.min(world.getLevelNumber(), GREETINGS.length - 1));
        List<DialogueNode> nodes = new ArrayList<>();

        if (firstTime) {
            nodes.add(new LineNode(Speaker.DWENDE, Mood.HAPPY, GREETINGS[lv]));
            if (world.getLevelNumber() == 0) {
                nodes.add(new LineNode(Speaker.HERO, "A... dwende? Are you real?"));
                nodes.add(new LineNode(Speaker.DWENDE, Mood.HAPPY, "As real as the mud under your feet! Every area has one of us. We watch over travelers."));
            }
        } else {
            nodes.add(new LineNode(Speaker.DWENDE, Mood.HAPPY, "Back again, " + hero() + "? Listen once more."));
        }
        for (String s : sentences("About this place: " + dw.getHint(), 120)) nodes.add(new LineNode(Speaker.DWENDE, s));

        if (dw.isSolved()) {
            nodes.add(new LineNode(Speaker.DWENDE, Mood.HAPPY, "You already have my gift. Go on, the night is waiting. Ingat!"));
        } else {
            nodes.add(new LineNode(Speaker.DWENDE, Mood.HAPPY, "I have a gift for you: the " + dw.getReward().getName() + ". Answer ONE bugtong rightly and it is yours. I will ask up to three."));
            nodes.add(new LineNode(Speaker.DWENDE, Mood.NEUTRAL, "But if all three go wrong, I will curse you for this whole area. Handa ka na ba?"));
            nodes.add(riddle(dw, player, world));
        }
        DialogueSession session = new DialogueSession(Speaker.DWENDE, nodes);
        session.setFarewell(List.of(new LineNode(Speaker.DWENDE, "Come back when you are ready, " + hero() + ". Ingat!")));
        return new StoryScene(session);
    }

    /** One of the three bugtong. Right or wrong, the dwende reacts and moves on to the next one; after the third he judges the hero. */
    private static ChoiceNode riddle(Dwende dw, Player player, World world) {
        return new ChoiceNode(Speaker.DWENDE, Mood.NEUTRAL, dw,
            s -> { GameAudio.play(Cue.RIDDLE_CORRECT); s.insertNext(after(dw, player, world, true)); },
            s -> { GameAudio.play(Cue.RIDDLE_WRONG); s.insertNext(after(dw, player, world, false)); });
    }

    private static List<DialogueNode> after(Dwende dw, Player player, World world, boolean right) {
        List<DialogueNode> n = new ArrayList<>();
        if (right) {                                                              // one right answer is enough: here is the gift
            n.add(new LineNode(Speaker.DWENDE, Mood.HAPPY, "Tama! Ang talino mo, " + hero() + "!"));
            n.add(new ActionNode(() -> giveReward(dw, player, world)));
            n.add(new LineNode(Speaker.DWENDE, Mood.HAPPY, "Take this: " + dw.getReward().getName() + ". " + dw.getReward().getDescription()));
            n.add(new LineNode(Speaker.HERO, "Maraming salamat po!"));
            n.add(new LineNode(Speaker.DWENDE, "Now go. The portal opens when every creature is gone. Ingat!"));
            return n;
        }
        n.add(new LineNode(Speaker.DWENDE, Mood.ANGRY, "Mali! Hmph. That was not the answer."));
        if (dw.questionsLeft() > 0) {                                             // wrong: the next bugtong (never one that was asked before)
            n.add(new LineNode(Speaker.DWENDE, Mood.NEUTRAL, dw.questionsLeft() == 1 ? "The last bugtong:" : "Here is the next bugtong:"));
            n.add(riddle(dw, player, world));
            return n;
        }
        Player.Curse c = new java.util.Random().nextBoolean() ? Player.Curse.SLOW : Player.Curse.WEAK;      // all three wrong: the curse
        n.add(new LineNode(Speaker.DWENDE, Mood.ANGRY, "Three bugtong, and not one right! Foolish child, take my curse!"));
        n.add(new ActionNode(() -> { player.setCurse(c); GameAudio.play(Cue.CURSE_CAST); }));
        n.add(new LineNode(Speaker.DWENDE, Mood.ANGRY, c == Player.Curse.SLOW ? "Your legs shall be heavy as wet clay until you leave this place!"
                : "Your arms shall be weak as reeds until you leave this place!"));
        n.add(new LineNode(Speaker.DWENDE, Mood.NEUTRAL, "I keep my gift for the wise. Go now."));
        return n;
    }

    private static void giveReward(Dwende dw, Player player, World world) {
        world.getParticles().fx("magic", player.getCenterX(), player.getY() + player.getHeight() - 12, 3.2);
        world.getParticles().fx("hit", player.getCenterX(), player.getCenterY(), 2.4);
        Reward r = dw.getReward();
        r.grantTo(player);
        GameAudio.play(Cue.REWARD_GET);
        EventBus.get().publish(EventBus.GameEvent.REWARD_RECEIVED, r);                          // the whole gift, so the screen can show what it does
    }

    // ================================================================== the bosses talk to the hero
    private static LineNode say(Speaker who, Mood mood, String text) { return new LineNode(who, mood, text); }
    private static LineNode say(Speaker who, String text) { return new LineNode(who, Mood.NEUTRAL, text); }
    private static ActionNode sound(Cue cue) { return new ActionNode(() -> GameAudio.play(cue)); }

    /** A short conversation between the hero and the boss of the area (Tikbalang in area 4, Kapre in area 5) at two moments: when they meet, and when the boss is defeated. */
    public static StoryScene bossTalk(World.BossTalk moment, int level) {
        boolean kapre = level >= 5;
        Speaker boss = kapre ? Speaker.KAPRE : Speaker.TIKBALANG;
        List<DialogueNode> n = new ArrayList<>();
        switch (moment) {
            case ENCOUNTER:
                if (!kapre) {
                    n.add(sound(Cue.TIKBALANG_IDLE));
                    n.add(say(boss, Mood.HAPPY, "Hehehe... another little human, lost on MY road."));
                    n.add(say(Speaker.HERO, "I am not lost. I am going home, and you are in my way."));
                    n.add(say(boss, Mood.HAPPY, "Home? Nobody leaves the Tikbalang's trail, bata. I lead the travelers astray... and I keep them."));
                    n.add(say(Speaker.HERO, "Then you will have to catch me."));
                    n.add(sound(Cue.TIKBALANG_NEIGH));
                    n.add(say(boss, Mood.ANGRY, "NEEEIGH! Run, little one! Run as fast as your legs allow!"));
                } else {
                    n.add(sound(Cue.KAPRE_LAUGH));
                    n.add(say(boss, Mood.HAPPY, "HAHAHA... so you are the human who has been waking my forest."));
                    n.add(say(Speaker.HERO, "You are the Kapre. The last of them."));
                    n.add(say(boss, Mood.HAPPY, "I have smoked beneath this balete for a thousand years. Nobody passes my tree."));
                    n.add(say(Speaker.HERO, "Then I will pass over you."));
                    n.add(sound(Cue.KAPRE_ROAR));
                    n.add(say(boss, Mood.ANGRY, "BRAVE... or foolish! Let the smoke swallow your eyes, little human!"));
                }
                break;
            default:                                                            // DEFEAT
                if (!kapre) {
                    n.add(sound(Cue.TIKBALANG_HURT));
                    n.add(say(boss, Mood.NEUTRAL, "Hrrk... you fight like the heroes in the old songs."));
                    n.add(say(Speaker.HERO, "Show me the way home."));
                    n.add(say(boss, Mood.HAPPY, "The portal is open, human. But beware... the Kapre waits at the end of the road."));
                } else {
                    n.add(sound(Cue.KAPRE_HURT));
                    n.add(say(boss, Mood.NEUTRAL, "No... the balete... the smoke... it fades..."));
                    n.add(say(Speaker.HERO, "It is over."));
                    n.add(say(boss, Mood.HAPPY, "You are the first to see it through, little one. Go home... and tell them the legends are true."));
                    n.add(say(Speaker.HERO, "I will."));
                }
        }
        return new StoryScene(new DialogueSession(boss, n));
    }

    /** Lola's goodbye after the Kapre is defeated. */
    public static StoryScene epilogue() {
        List<DialogueNode> n = new ArrayList<>();
        n.add(new LineNode(Speaker.LOLA, Mood.HAPPY, "The Kapre is gone, apo. The forest breathes again."));
        n.add(new LineNode(Speaker.HERO, "I never believed in any of it, Lola. Not until tonight."));
        n.add(new LineNode(Speaker.LOLA, Mood.HAPPY, "Now you do. That is how the old stories stay alive. Come, apo, the stew is ready."));
        return new StoryScene(new DialogueSession(Speaker.LOLA, n));
    }

    // ================================================================== Lola tells the story of each new area
    /** The little scene at the start of an area (null if the area has none). */
    public static StoryScene areaIntro(int level) {
        List<DialogueNode> n = new ArrayList<>();
        switch (level) {
            case 1:
                n.add(new LineNode(Speaker.LOLA, "The forest of the engkanto, apo. It is beautiful... and it is hungry."));
                n.add(new LineNode(Speaker.HERO, "I will be careful, Lola."));
                n.add(new LineNode(Speaker.LOLA, Mood.HAPPY, "Garlic for the aswang, holy water for the ghosts. And listen for the clicking of the tiktik."));
                break;
            case 2:
                n.add(new LineNode(Speaker.LOLA, "Below the roots lies a cave of crystal. The water there drips like a slow clock."));
                n.add(new LineNode(Speaker.HERO, "It is so dark, Lola."));
                n.add(new LineNode(Speaker.LOLA, "Then keep moving. The cave remembers those who stay."));
                break;
            case 3:
                n.add(new LineNode(Speaker.LOLA, "The old graveyard. In my day, we never walked it after sundown."));
                n.add(new LineNode(Speaker.HERO, "Why not?"));
                n.add(new LineNode(Speaker.LOLA, Mood.ANGRY, "Because the graves open for the living, apo. Do not look back."));
                break;
            case 4:
                n.add(new LineNode(Speaker.LOLA, "The Lord of the Tikbalang guards this way. He can turn the world upside down."));
                n.add(new LineNode(Speaker.HERO, "Then I will keep my feet on the ground."));
                n.add(new LineNode(Speaker.LOLA, Mood.HAPPY, "His tricks against your wits, apo. Use the ledges."));
                break;
            case 5:
                n.add(new LineNode(Speaker.LOLA, "The blood moon, and the Kapre in its light. He is as old as the balete tree."));
                n.add(new LineNode(Speaker.HERO, "Is he truly so strong?"));
                n.add(new LineNode(Speaker.LOLA, "Strong, yes. But he blinds you with smoke because he fears your eyes. Go, apo."));
                break;
            default:
                return null;
        }
        return new StoryScene(new DialogueSession(Speaker.LOLA, n));
    }
}

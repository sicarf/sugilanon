package sugilanon.player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Queue;

/**
 * Holds the 14 bugtong of the game. Every area has its own set of three, never shared with another area (the tutorial gets the easiest ones),
 * asked in a shuffled order as a QUEUE (FIFO). The wrong choices are the answers of other bugtong, shuffled for each question.
 */
public final class RiddleBank {
    public static final int PER_AREA = 3;

    private static final String[][] BUGTONG = {
        /* 0  */ { "May ngipin walang bibig, ginagamit sa buhok na sabog at sabik.", "Suklay" },
        /* 1  */ { "Dalawang balon, hindi malingon.", "Mata" },
        /* 2  */ { "May kamay ngunit walang daliri, may mukha ngunit hindi ngumiti.", "Orasan" },
        /* 3  */ { "Hindi tao, hindi hayop, may suot na sombrero sa ibabaw ng ulo.", "Kabute" },
        /* 4  */ { "May leeg ngunit walang ulo, may katawan ngunit walang paa.", "Bote" },
        /* 5  */ { "Isang bahay na maraming silid, bawat silid ay may butil na puti.", "Granada" },
        /* 6  */ { "Habang kinakain, lalo pang umiikli; kapag natapos, wala nang matitira.", "Kandila" },
        /* 7  */ { "Hindi ibon, ngunit lumilipad; walang pakpak, ngunit sa hangin sumasabay.", "Saranggola" },
        /* 8  */ { "May puno ngunit walang dahon, may pahina ngunit hindi halaman.", "Aklat" },
        /* 9  */ { "Kasama mo saan ka man magpunta, ngunit nawawala kapag madilim na.", "Anino" },
        /* 10 */ { "Isang bilog na tila mata, sa gabi'y sumisilip sa tuwa.", "Buwan" },
        /* 11 */ { "May katawan ngunit walang buto, may balat ngunit hindi tao.", "Saging" },
        /* 12 */ { "Maliit na sundalo, nakatayo sa isang tabi; kapag ginamit, butas ang naiiwan sa tabi.", "Karayom" },
        /* 13 */ { "Sa umaga'y apat ang paa, sa tanghali'y dalawa, sa gabi'y tatlo na.", "Tao" },
        /* 14 */ { "Bahay ni Kiko, walang pinto, walang bintana.", "Itlog" },
        /* 15 */ { "Isang balong malalim, puno ng patalim.", "Bibig" },
        /* 16 */ { "Buhok ni Adan, hindi mabilang.", "Ulan" },
        /* 17 */ { "Baboy ko sa pulo, ang balahibo'y pako.", "Langka" }
    };

    /** Which bugtong each area may ask (up to three). All 18 are different: a bugtong is never asked twice in the whole game. */
    private static final int[][] AREAS = {
        { 1, 3, 10 },        // tutorial (easy): Mata, Kabute, Buwan
        { 0, 4, 11 },        // Suklay, Bote, Saging
        { 6, 7, 8 },         // Kandila, Saranggola, Aklat
        { 2, 9, 12 },        // Orasan, Anino, Karayom
        { 14, 15, 16 },      // Itlog, Bibig, Ulan
        { 17, 5, 13 }        // Langka, Granada, Tao
    };

    private RiddleBank() { }

    /** The three bugtong of an area, in shuffled order. */
    public static Queue<Riddle> forArea(int area) {
        int[] ids = AREAS[Math.max(0, Math.min(area, AREAS.length - 1))];
        List<Riddle> list = new ArrayList<>();
        for (int id : ids) {
            List<String> others = new ArrayList<>();
            for (int i = 0; i < BUGTONG.length; i++) if (i != id) others.add(BUGTONG[i][1]);
            Collections.shuffle(others);
            list.add(new Riddle(BUGTONG[id][0], BUGTONG[id][1], others.get(0), others.get(1), others.get(2)));
        }
        Collections.shuffle(list);
        return new ArrayDeque<>(list);
    }
}

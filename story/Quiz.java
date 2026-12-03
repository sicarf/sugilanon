package sugilanon.story;

import sugilanon.player.*;

/**
 * INTERFACE (abstraction): anything that can ask a riddle and judge the answer. The dialogue only knows this small contract,
 * so it works with a dwende today and could work with any other quiz-giver tomorrow (dependency inversion).
 */
public interface Quiz {
    /** The riddle being asked now. */
    Riddle current();

    /** Judges the answer. A wrong answer moves on to another riddle. Returns true if it was right. */
    boolean answer(int choice);
}

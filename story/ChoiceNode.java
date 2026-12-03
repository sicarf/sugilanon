package sugilanon.story;

import java.util.function.Consumer;

/**
 * INHERITANCE + STRATEGY: a question with four answers. What happens after a right or wrong answer is passed in as two small
 * functions (strategies), so the same node class serves every dwende and every riddle.
 */
public final class ChoiceNode extends DialogueNode {
    private final Speaker speaker;
    private final Mood mood;
    private final Quiz quiz;
    private final Consumer<DialogueSession> onCorrect, onWrong;

    public ChoiceNode(Speaker speaker, Mood mood, Quiz quiz, Consumer<DialogueSession> onCorrect, Consumer<DialogueSession> onWrong) {
        this.speaker = speaker; this.mood = mood; this.quiz = quiz; this.onCorrect = onCorrect; this.onWrong = onWrong;
    }

    public Speaker getSpeaker() { return speaker; }
    public Mood getMood() { return mood; }
    public Quiz getQuiz() { return quiz; }

    @Override public void enter(DialogueSession session) { session.showChoice(this); }

    /** Called by the session when the player picks an answer. */
    void answer(DialogueSession session, int index) {
        if (quiz.answer(index)) onCorrect.accept(session);
        else onWrong.accept(session);
    }
}

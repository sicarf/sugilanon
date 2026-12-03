package sugilanon.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One bugtong (riddle). Choices are shuffled (Collections.shuffle = Fisher-Yates algorithm). */
public class Riddle {
    private final String question;
    private final List<String> choices = new ArrayList<>();
    private final int correctIndex;

    public Riddle(String question, String correct, String... wrong) {
        this.question = question;
        choices.add(correct);
        Collections.addAll(choices, wrong);
        Collections.shuffle(choices);
        this.correctIndex = choices.indexOf(correct);
    }

    public String getQuestion() { return question; }
    public List<String> getChoices() { return choices; }
    public boolean isCorrect(int index) { return index == correctIndex; }
}

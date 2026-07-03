package Question;

import java.io.Serializable;
import java.util.List;

public class Question implements Serializable {
    

    public String question;
    public List<String> options;

    public int correct;
    public int points;

    public Question(String question, List<String> options, int correct, int points) {
        this.question = question;
        this.options = options;
        this.correct = correct;
        this.points = points;
    }

    public String getQuestion() {
        return question;
    }

    public List<String> getOptions() {
        return options;
    }

    public int getAnswer() {
        return correct;
    }

    public int getScore() {
        return points;
    }
}


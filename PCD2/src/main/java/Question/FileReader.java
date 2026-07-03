package Question;

import java.io.IOException;
import java.io.Reader;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;

public class FileReader implements Serializable {


    private List<Question> allQuestions = new ArrayList<>();

    public List<Question> getAllQuestions() {
        return allQuestions;
    }

    public void readFile() {
        Path path = Path.of("src/main/resources/perguntas.json");

        if (path == null) {
            System.err.println("Erro ao ler ficheiro: perguntas.json nao encontrado");
            allQuestions = new ArrayList<>();
            return;
        }

        try (Reader reader = Files.newBufferedReader(path)) {
            Gson gson = new Gson();
            QuizFile quizFile = gson.fromJson(reader, QuizFile.class);
            allQuestions = (quizFile != null && quizFile.questions != null)
                    ? quizFile.questions
                    : new ArrayList<>();

        } catch (IOException e) {
            System.err.println("Erro ao ler ficheiro: " + path.toAbsolutePath());
            allQuestions = new ArrayList<>();
        }
    }


    private static class QuizFile {
        List<Question> questions;
    }
}

package ru.courseplatform.service;

import ru.courseplatform.entity.QuestionType;

import java.util.Map;
import java.util.Set;

final class QuizScoring {
    record Key(QuestionType type, Set<Long> available, Set<Long> correct) {}

    private QuizScoring() {}

    static int score(Map<Long, Key> questions, Map<Long, Set<Long>> answers) {
        if (!questions.keySet().containsAll(answers.keySet())) {
            throw PlatformException.invalid("Передан вопрос, которого нет в тесте");
        }
        int score = 0;
        for (Map.Entry<Long, Key> entry : questions.entrySet()) {
            Key key = entry.getValue();
            Set<Long> selected = answers.getOrDefault(entry.getKey(), Set.of());
            if (!key.available().containsAll(selected)) {
                throw PlatformException.invalid("Вариант ответа не относится к вопросу #" + entry.getKey());
            }
            if (key.type() == QuestionType.SINGLE_CHOICE && selected.size() > 1) {
                throw PlatformException.invalid("В вопросе #" + entry.getKey() + " допустим один ответ");
            }
            if (key.correct().equals(selected)) {
                score++;
            }
        }
        return score;
    }
}

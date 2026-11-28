package ru.courseplatform.service;

import org.junit.jupiter.api.Test;
import ru.courseplatform.entity.QuestionType;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

class QuizScoringTest {
    private final Map<Long, QuizScoring.Key> key = Map.of(
            1L, new QuizScoring.Key(QuestionType.MULTIPLE_CHOICE, Set.of(11L, 12L, 13L), Set.of(11L, 13L)),
            2L, new QuizScoring.Key(QuestionType.SINGLE_CHOICE, Set.of(21L, 22L), Set.of(22L)));

    @Test
    void countsExactSetsRegardlessOfOrder() {
        assertThat(QuizScoring.score(key, Map.of(1L, Set.of(13L, 11L), 2L, Set.of(22L)))).isEqualTo(2);
    }

    @Test
    void givesNoPointsForPartialAndMissingAnswers() {
        assertThat(QuizScoring.score(key, Map.of(1L, Set.of(11L)))).isZero();
    }

    @Test
    void rejectsUnknownQuestion() {
        assertThatThrownBy(() -> QuizScoring.score(key, Map.of(9L, Set.of(11L)))).hasMessageContaining("нет в тесте");
    }

    @Test
    void rejectsTwoAnswersToSingleChoiceQuestion() {
        assertThatThrownBy(() -> QuizScoring.score(key, Map.of(2L, Set.of(21L, 22L))))
                .hasMessageContaining("один ответ");
    }
}

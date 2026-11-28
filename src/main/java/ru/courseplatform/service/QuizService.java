package ru.courseplatform.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.courseplatform.entity.*;
import ru.courseplatform.repository.*;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static ru.courseplatform.service.CatalogService.*;
import static ru.courseplatform.service.Models.*;

@Service
@Transactional
public class QuizService {
    private final QuizRepository quizzes;
    private final CourseModuleRepository modules;
    private final UserRepository users;
    private final EnrollmentRepository enrollments;
    private final QuizSubmissionRepository results;

    public QuizService(QuizRepository quizzes, CourseModuleRepository modules, UserRepository users,
                       EnrollmentRepository enrollments, QuizSubmissionRepository results) {
        this.quizzes = quizzes;
        this.modules = modules;
        this.users = users;
        this.enrollments = enrollments;
        this.results = results;
    }

    public QuizView create(long moduleId, QuizInput input) {
        CourseModule module = get(modules, moduleId, "Модуль");
        if (quizzes.existsByModuleId(moduleId)) {
            throw PlatformException.conflict("У модуля уже есть тест");
        }
        Quiz quiz = new Quiz();
        quiz.setModule(module);
        quiz.setTitle(input.title().strip());
        for (QuestionInput item : input.questions()) {
            long correctCount = item.options().stream().filter(OptionInput::correct).count();
            if (correctCount == 0 || (item.type() == QuestionType.SINGLE_CHOICE && correctCount != 1)) {
                throw PlatformException.invalid("Проверьте количество правильных ответов: " + item.text());
            }
            Question question = new Question();
            question.setQuiz(quiz);
            question.setText(item.text().strip());
            question.setType(item.type());
            quiz.getQuestions().add(question);
            for (OptionInput optionInput : item.options()) {
                AnswerOption option = new AnswerOption();
                option.setQuestion(question);
                option.setText(optionInput.text().strip());
                option.setCorrect(optionInput.correct());
                question.getOptions().add(option);
            }
        }
        return view(quizzes.save(quiz));
    }

    @Transactional(readOnly = true)
    public QuizView quiz(long id) {
        return view(get(quizzes, id, "Тест"));
    }

    @Transactional(readOnly = true)
    public QuizView moduleQuiz(long moduleId) {
        return quizzes.findByModuleId(moduleId).map(QuizService::view)
                .orElseThrow(() -> PlatformException.missing("Тест модуля", moduleId));
    }

    public QuizResult take(long id, QuizAttempt attempt) {
        Quiz quiz = get(quizzes, id, "Тест");
        User student = requireRole(users, attempt.studentId(), Role.STUDENT);
        LearningService.requireEnrollment(enrollments, quiz.getModule().getCourse().getId(), student.getId());
        Map<Long, QuizScoring.Key> answerKey = new LinkedHashMap<>();
        for (Question question : quiz.getQuestions()) {
            Set<Long> available = question.getOptions().stream().map(AnswerOption::getId).collect(Collectors.toSet());
            Set<Long> correct = question.getOptions().stream().filter(AnswerOption::isCorrect)
                    .map(AnswerOption::getId).collect(Collectors.toSet());
            answerKey.put(question.getId(), new QuizScoring.Key(question.getType(), available, correct));
        }
        QuizSubmission result = new QuizSubmission();
        result.setQuiz(quiz);
        result.setStudent(student);
        result.setScore(QuizScoring.score(answerKey, attempt.answers()));
        result.setMaxScore(answerKey.size());
        result.setTakenAt(Instant.now());
        return resultView(results.save(result));
    }

    @Transactional(readOnly = true)
    public List<QuizResult> quizResults(long id) {
        get(quizzes, id, "Тест");
        return results.findAllByQuizIdOrderById(id).stream().map(QuizService::resultView).toList();
    }

    @Transactional(readOnly = true)
    public List<QuizResult> studentResults(long id) {
        requireRole(users, id, Role.STUDENT);
        return results.findAllByStudentIdOrderById(id).stream().map(QuizService::resultView).toList();
    }

    private static QuizView view(Quiz quiz) {
        List<QuestionView> questions = quiz.getQuestions().stream()
                .map(q -> new QuestionView(q.getId(), q.getText(), q.getType(),
                        q.getOptions().stream().map(o -> new Named(o.getId(), o.getText())).toList()))
                .toList();
        return new QuizView(quiz.getId(), quiz.getModule().getId(), quiz.getTitle(), questions);
    }

    private static QuizResult resultView(QuizSubmission result) {
        return new QuizResult(result.getId(), result.getQuiz().getId(), result.getStudent().getId(),
                result.getScore(), result.getMaxScore(), result.getTakenAt());
    }
}

package ru.courseplatform.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.courseplatform.service.QuizService;
import java.util.List;

import static ru.courseplatform.service.Models.*;

@RestController
@RequestMapping("/api")
public class QuizController {
    private final QuizService service;

    public QuizController(QuizService service) {
        this.service = service;
    }

    @PostMapping("/modules/{id}/quiz")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizView create(@PathVariable @Positive long id, @Valid @RequestBody QuizInput input) {
        return service.create(id, input);
    }

    @GetMapping("/quizzes/{id}")
    public QuizView quiz(@PathVariable @Positive long id) {
        return service.quiz(id);
    }

    @GetMapping("/modules/{id}/quiz")
    public QuizView moduleQuiz(@PathVariable @Positive long id) {
        return service.moduleQuiz(id);
    }

    @PostMapping("/quizzes/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizResult take(@PathVariable @Positive long id, @Valid @RequestBody QuizAttempt input) {
        return service.take(id, input);
    }

    @GetMapping("/quizzes/{id}/attempts")
    public List<QuizResult> quizResults(@PathVariable @Positive long id) {
        return service.quizResults(id);
    }

    @GetMapping("/users/{id}/quiz-results")
    public List<QuizResult> studentResults(@PathVariable @Positive long id) {
        return service.studentResults(id);
    }
}

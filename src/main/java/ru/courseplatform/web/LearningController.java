package ru.courseplatform.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.courseplatform.service.LearningService;
import java.util.List;

import static ru.courseplatform.service.Models.*;

@RestController
@RequestMapping("/api")
public class LearningController {
    private final LearningService service;

    public LearningController(LearningService service) {
        this.service = service;
    }

    @PostMapping("/courses/{id}/enroll")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentView enroll(@PathVariable @Positive long id, @RequestParam @Positive long user) {
        return service.enroll(id, user);
    }

    @DeleteMapping("/courses/{id}/enroll")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unenroll(@PathVariable @Positive long id, @RequestParam @Positive long user) {
        service.unenroll(id, user);
    }

    @PatchMapping("/courses/{id}/enroll")
    public EnrollmentView changeStatus(@PathVariable @Positive long id, @RequestParam @Positive long user, @Valid @RequestBody EnrollmentUpdate input) {
        return service.changeStatus(id, user, input);
    }

    @GetMapping("/courses/{id}/enrollments")
    public List<EnrollmentView> courseEnrollments(@PathVariable @Positive long id) {
        return service.courseEnrollments(id);
    }

    @GetMapping("/users/{id}/enrollments")
    public List<EnrollmentView> studentEnrollments(@PathVariable @Positive long id) {
        return service.studentEnrollments(id);
    }

    @PostMapping("/lessons/{id}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentView addAssignment(@PathVariable @Positive long id, @Valid @RequestBody AssignmentInput input) {
        return service.addAssignment(id, input);
    }

    @GetMapping("/lessons/{id}/assignments")
    public List<AssignmentView> lessonAssignments(@PathVariable @Positive long id) {
        return service.lessonAssignments(id);
    }

    @GetMapping("/users/{id}/assignments")
    public List<AssignmentView> studentAssignments(@PathVariable @Positive long id) {
        return service.studentAssignments(id);
    }

    @PostMapping("/assignments/{id}/submit")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmissionView submit(@PathVariable @Positive long id, @Valid @RequestBody SubmissionInput input) {
        return service.submit(id, input);
    }

    @PatchMapping("/submissions/{id}/grade")
    public SubmissionView grade(@PathVariable @Positive long id, @Valid @RequestBody GradeInput input) {
        return service.grade(id, input);
    }

    @GetMapping("/assignments/{id}/submissions")
    public List<SubmissionView> assignmentSubmissions(@PathVariable @Positive long id) {
        return service.assignmentSubmissions(id);
    }

    @GetMapping("/users/{id}/submissions")
    public List<SubmissionView> studentSubmissions(@PathVariable @Positive long id) {
        return service.studentSubmissions(id);
    }

    @GetMapping("/courses/{id}/reviews")
    public List<ReviewView> reviews(@PathVariable @Positive long id) {
        return service.reviews(id);
    }

    @PostMapping("/courses/{id}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewView addReview(@PathVariable @Positive long id, @Valid @RequestBody ReviewInput input) {
        return service.addReview(id, input);
    }
}

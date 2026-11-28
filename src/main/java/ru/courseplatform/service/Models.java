package ru.courseplatform.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import ru.courseplatform.entity.EnrollmentStatus;
import ru.courseplatform.entity.QuestionType;
import ru.courseplatform.entity.Role;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Models {
    private Models() {}

    public record UserInput(@NotBlank @Size(max = 160) String name,
                            @NotBlank @Email @Size(max = 254) String email, @NotNull Role role) {}
    public record UserView(long id, String name, String email, Role role) {}
    public record NameInput(@NotBlank @Size(max = 80) String name) {}
    public record Named(long id, String name) {}
    public record CourseInput(@NotBlank @Size(max = 160) String title, @Size(max = 3000) String description,
                              @Positive long categoryId, @Positive long teacherId,
                              Set<@NotNull @Positive Long> tagIds) {}
    public record CourseSummary(long id, String title, String description, Named category, Named teacher) {}
    public record CourseView(CourseSummary course, List<Named> tags, List<ModuleView> modules) {}
    public record ModuleInput(@NotBlank @Size(max = 160) String title, @PositiveOrZero int position) {}
    public record ModuleView(long id, String title, int position, List<LessonView> lessons) {}
    public record LessonInput(@NotBlank @Size(max = 160) String title,
                              @NotBlank @Size(max = 8000) String content, @PositiveOrZero int position) {}
    public record LessonView(long id, String title, String content, int position) {}
    public record MaterialInput(@NotBlank @Size(max = 160) String title, @NotBlank @Size(max = 1000) String url) {}
    public record MaterialView(long id, String title, String url) {}
    public record SessionInput(@NotBlank @Size(max = 160) String title, @NotNull Instant startsAt,
                               @NotNull Instant endsAt, @Size(max = 1000) String meetingUrl) {}
    public record SessionView(long id, String title, Instant startsAt, Instant endsAt, String meetingUrl) {}

    public record EnrollmentView(long id, Named student, Named course, Instant enrolledAt, EnrollmentStatus status) {}
    public record EnrollmentUpdate(@NotNull EnrollmentStatus status) {}
    public record AssignmentInput(@NotBlank @Size(max = 160) String title,
                                  @NotBlank @Size(max = 5000) String description,
                                  @NotNull Instant dueAt, @Positive int maxScore) {}
    public record AssignmentView(long id, long lessonId, String title, String description, Instant dueAt, int maxScore) {}
    public record SubmissionInput(@Positive long studentId, @NotBlank @Size(max = 10000) String content) {}
    public record GradeInput(@Positive long teacherId, @NotNull @PositiveOrZero Integer score,
                             @Size(max = 3000) String feedback) {}
    public record SubmissionView(long id, long assignmentId, long studentId, Instant submittedAt,
                                 String content, Integer score, String feedback) {}

    public record QuizInput(@NotBlank @Size(max = 160) String title,
                            @NotEmpty @Size(max = 100) List<@NotNull @Valid QuestionInput> questions) {}
    public record QuestionInput(@NotBlank @Size(max = 2000) String text, @NotNull QuestionType type,
                                @NotNull @Size(min = 2, max = 15) List<@NotNull @Valid OptionInput> options) {}
    public record OptionInput(@NotBlank @Size(max = 1000) String text, boolean correct) {}
    public record QuizView(long id, long moduleId, String title, List<QuestionView> questions) {}
    public record QuestionView(long id, String text, QuestionType type, List<Named> options) {}
    public record QuizAttempt(@Positive long studentId,
                              @NotNull Map<@NotNull @Positive Long, @NotNull Set<@NotNull @Positive Long>> answers) {}
    public record QuizResult(long id, long quizId, long studentId, int score, int maxScore, Instant takenAt) {}

    public record ReviewInput(@Positive long studentId, @Min(1) @Max(5) int rating,
                              @Size(max = 2000) String comment) {}
    public record ReviewView(long id, Named student, int rating, String comment, Instant createdAt) {}
}

package ru.courseplatform;

import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ru.courseplatform.entity.EnrollmentStatus;
import ru.courseplatform.entity.QuestionType;
import ru.courseplatform.entity.Role;
import ru.courseplatform.repository.CourseModuleRepository;
import ru.courseplatform.repository.CourseRepository;
import ru.courseplatform.repository.LessonRepository;
import ru.courseplatform.service.*;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static ru.courseplatform.service.Models.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class PlatformIntegrationTest {
    @Autowired CatalogService catalog;
    @Autowired LearningService learning;
    @Autowired QuizService quizzes;
    @Autowired CourseRepository courses;
    @Autowired CourseModuleRepository modules;
    @Autowired LessonRepository lessons;
    @Autowired MockMvc mvc;

    private long teacher;
    private long student;
    private long category;
    private long course;
    private long module;
    private long lesson;

    @BeforeEach
    void createCourse() {
        String suffix = UUID.randomUUID().toString();
        teacher = catalog.createUser(new UserInput("Преподаватель", "teacher-" + suffix + "@example.test", Role.TEACHER)).id();
        student = catalog.createUser(new UserInput("Студент", "student-" + suffix + "@example.test", Role.STUDENT)).id();
        category = catalog.createCategory(new NameInput("Разработка " + suffix)).id();
        course = catalog.createCourse(new CourseInput("ORM", "Введение", category, teacher, Set.of())).id();
        module = catalog.addModule(course, new ModuleInput("Модуль 1", 1)).id();
        lesson = catalog.addLesson(module, new LessonInput("JPA", "Первичный ключ", 1)).id();
    }

    @Test
    void updatesCourseAndLoadsItsStructure() {
        long tag = catalog.createTag(new NameInput(UUID.randomUUID().toString())).id();
        catalog.updateCourse(course, new CourseInput("Hibernate", "Новое описание", category, teacher, Set.of(tag)));
        CourseView view = catalog.course(course);
        assertThat(view.course().title()).isEqualTo("Hibernate");
        assertThat(view.tags()).extracting(Named::id).containsExactly(tag);
        assertThat(view.modules().get(0).lessons()).extracting(LessonView::id).containsExactly(lesson);
    }

    @Test
    void showsLazyCollectionOutsideRepositoryTransaction() {
        var detached = courses.findById(course).orElseThrow();
        assertThatThrownBy(() -> detached.getModules().size()).isInstanceOf(LazyInitializationException.class);
        assertThat(catalog.course(course).modules()).hasSize(1);
    }

    @Test
    void deletesEmptyCourseAndItsOwnedContent() {
        catalog.addMaterial(lesson, new MaterialInput("Спецификация", "https://jakarta.ee"));
        assignmentAt(Instant.now().plusSeconds(60));
        catalog.deleteCourse(course);
        assertThat(courses.existsById(course)).isFalse();
        assertThat(modules.existsById(module)).isFalse();
        assertThat(lessons.existsById(lesson)).isFalse();
    }

    @Test
    void refusesDeletionWhenStudentIsEnrolled() {
        learning.enroll(course, student);
        assertThatThrownBy(() -> catalog.deleteCourse(course)).isInstanceOf(PlatformException.class);
        assertThat(courses.existsById(course)).isTrue();
    }

    @Test
    void listsEnrollmentFromBothSidesAndCanUnenroll() {
        learning.enroll(course, student);
        assertThat(learning.courseEnrollments(course)).hasSize(1);
        assertThat(learning.studentEnrollments(student)).hasSize(1);
        learning.unenroll(course, student);
        assertThat(learning.courseEnrollments(course)).isEmpty();
    }

    @Test
    void rejectsDuplicateEnrollmentAndChangesStatus() {
        learning.enroll(course, student);
        assertThatThrownBy(() -> learning.enroll(course, student)).isInstanceOf(PlatformException.class);
        learning.changeStatus(course, student, new EnrollmentUpdate(EnrollmentStatus.COMPLETED));
        assertThat(learning.studentEnrollments(student).get(0).status()).isEqualTo(EnrollmentStatus.COMPLETED);
    }

    @Test
    void checksRolesWhenCreatingCourseOrEnrollment() {
        assertThatThrownBy(() -> catalog.createCourse(new CourseInput("Курс", null, category, student, Set.of())))
                .isInstanceOf(PlatformException.class);
        assertThatThrownBy(() -> learning.enroll(course, teacher)).isInstanceOf(PlatformException.class);
    }

    @Test
    void storesAndGradesSubmission() {
        learning.enroll(course, student);
        long assignment = assignmentAt(Instant.now().plusSeconds(300));
        assertThat(learning.studentAssignments(student)).extracting(AssignmentView::id).containsExactly(assignment);
        SubmissionView work = learning.submit(assignment, new SubmissionInput(student, "Модуль хранит внешний ключ."));
        assertThat(work.score()).isNull();
        learning.grade(work.id(), new GradeInput(teacher, 8, "Пример принят"));
        assertThat(learning.assignmentSubmissions(assignment).get(0).score()).isEqualTo(8);
        assertThat(learning.studentSubmissions(student).get(0).feedback()).isEqualTo("Пример принят");
    }

    @Test
    void rejectsSubmissionWithoutEnrollmentAndAfterDeadline() {
        long assignment = assignmentAt(Instant.now().minusSeconds(300));
        var input = new SubmissionInput(student, "Решение");
        assertThatThrownBy(() -> learning.submit(assignment, input)).hasMessageContaining("запишитесь");
        learning.enroll(course, student);
        assertThatThrownBy(() -> learning.submit(assignment, input)).hasMessageContaining("истёк");
    }

    @Test
    void protectsSubmissionFromDuplicatesAndInvalidGrade() {
        learning.enroll(course, student);
        long assignment = assignmentAt(Instant.now().plusSeconds(300));
        var input = new SubmissionInput(student, "Решение");
        long id = learning.submit(assignment, input).id();
        assertThatThrownBy(() -> learning.submit(assignment, input)).hasMessageContaining("уже отправлено");
        assertThatThrownBy(() -> learning.grade(id, new GradeInput(teacher, 11, null))).hasMessageContaining("до 10");
    }

    @Test
    void savesQuizResultAndHidesAnswerKey() throws Exception {
        learning.enroll(course, student);
        QuizView quiz = quiz();
        QuestionView question = quiz.questions().get(0);
        QuizResult result = quizzes.take(quiz.id(), new QuizAttempt(student,
                Map.of(question.id(), Set.of(question.options().get(0).id()))));
        assertThat(result.score()).isEqualTo(1);
        assertThat(quizzes.quizResults(quiz.id())).hasSize(1);
        assertThat(quizzes.studentResults(student)).hasSize(1);
        mvc.perform(get("/api/quizzes/{id}", quiz.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].options[0].correct").doesNotExist());
    }

    @Test
    void rejectsQuizAnswerFromAnotherQuestion() {
        learning.enroll(course, student);
        QuizView quiz = quiz();
        long question = quiz.questions().get(0).id();
        assertThatThrownBy(() -> quizzes.take(quiz.id(), new QuizAttempt(student, Map.of(question, Set.of(Long.MAX_VALUE)))))
                .hasMessageContaining("не относится");
        assertThat(quizzes.quizResults(quiz.id())).isEmpty();
    }

    @Test
    void listsScheduleInTimeOrderAndValidatesInterval() {
        Instant now = Instant.now();
        catalog.addSession(course, new SessionInput("Позже", now.plus(Duration.ofHours(2)), now.plus(Duration.ofHours(3)), null));
        catalog.addSession(course, new SessionInput("Раньше", now, now.plus(Duration.ofHours(1)), null));
        assertThat(catalog.schedule(course)).extracting(SessionView::title).containsExactly("Раньше", "Позже");
        assertThatThrownBy(() -> catalog.addSession(course, new SessionInput("Ошибка", now, now, null)))
                .isInstanceOf(PlatformException.class);
    }

    @Test
    void apiReturnsValidationAndNotFoundErrors() throws Exception {
        mvc.perform(get("/api/courses/{id}", Long.MAX_VALUE)).andExpect(status().isNotFound());
        mvc.perform(post("/api/courses").contentType("application/json").content("""
                {"title":"","categoryId":0,"teacherId":0}
                """)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void apiCreatesEnrollmentAndReturnsConflictOnDuplicate() throws Exception {
        mvc.perform(post("/api/courses/{id}/enroll", course).param("user", String.valueOf(student)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(post("/api/courses/{id}/enroll", course).param("user", String.valueOf(student)))
                .andExpect(status().isConflict());
    }

    private long assignmentAt(Instant deadline) {
        return learning.addAssignment(lesson, new AssignmentInput("Связи", "Описать владельца связи", deadline, 10)).id();
    }

    private QuizView quiz() {
        return quizzes.create(module, new QuizInput("ORM", List.of(new QuestionInput(
                "Аннотация для сущности?", QuestionType.SINGLE_CHOICE,
                List.of(new OptionInput("@Entity", true), new OptionInput("@Id", false))))));
    }
}

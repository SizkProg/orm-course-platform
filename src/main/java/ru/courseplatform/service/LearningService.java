package ru.courseplatform.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.courseplatform.entity.*;
import ru.courseplatform.repository.*;

import java.time.Instant;
import java.util.List;

import static ru.courseplatform.service.CatalogService.*;
import static ru.courseplatform.service.Models.*;

@Service
@Transactional
public class LearningService {
    private final UserRepository users;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final LessonRepository lessons;
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final CourseReviewRepository reviews;

    public LearningService(UserRepository users, CourseRepository courses, EnrollmentRepository enrollments,
                           LessonRepository lessons, AssignmentRepository assignments,
                           SubmissionRepository submissions, CourseReviewRepository reviews) {
        this.users = users;
        this.courses = courses;
        this.enrollments = enrollments;
        this.lessons = lessons;
        this.assignments = assignments;
        this.submissions = submissions;
        this.reviews = reviews;
    }

    public EnrollmentView enroll(long courseId, long studentId) {
        Course course = get(courses, courseId, "Курс");
        User student = requireRole(users, studentId, Role.STUDENT);
        if (enrollments.existsByCourseIdAndStudentId(courseId, studentId)) {
            throw PlatformException.conflict("Студент уже записан на курс");
        }
        Enrollment enrollment = new Enrollment();
        enrollment.setCourse(course);
        enrollment.setStudent(student);
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollment.setEnrolledAt(Instant.now());
        return enrollmentView(enrollments.save(enrollment));
    }

    public void unenroll(long courseId, long studentId) {
        enrollments.delete(findEnrollment(courseId, studentId));
    }

    public EnrollmentView changeStatus(long courseId, long studentId, EnrollmentUpdate update) {
        Enrollment enrollment = findEnrollment(courseId, studentId);
        enrollment.setStatus(update.status());
        return enrollmentView(enrollment);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentView> courseEnrollments(long courseId) {
        get(courses, courseId, "Курс");
        return enrollments.findAllByCourseIdOrderById(courseId).stream().map(LearningService::enrollmentView).toList();
    }

    @Transactional(readOnly = true)
    public List<EnrollmentView> studentEnrollments(long studentId) {
        requireRole(users, studentId, Role.STUDENT);
        return enrollments.findAllByStudentIdOrderById(studentId).stream().map(LearningService::enrollmentView).toList();
    }

    public AssignmentView addAssignment(long lessonId, AssignmentInput input) {
        Assignment assignment = new Assignment();
        assignment.setLesson(get(lessons, lessonId, "Урок"));
        assignment.setTitle(input.title().strip());
        assignment.setDescription(input.description());
        assignment.setDueAt(input.dueAt());
        assignment.setMaxScore(input.maxScore());
        return assignmentView(assignments.save(assignment));
    }

    @Transactional(readOnly = true)
    public List<AssignmentView> lessonAssignments(long lessonId) {
        return get(lessons, lessonId, "Урок").getAssignments().stream().map(LearningService::assignmentView).toList();
    }

    @Transactional(readOnly = true)
    public List<AssignmentView> studentAssignments(long studentId) {
        requireRole(users, studentId, Role.STUDENT);
        List<Long> ids = enrollments.findAllByStudentIdOrderById(studentId).stream()
                .map(e -> e.getCourse().getId()).toList();
        return ids.isEmpty() ? List.of() : assignments.findAllByLessonModuleCourseIdInOrderByDueAt(ids).stream()
                .map(LearningService::assignmentView).toList();
    }

    public SubmissionView submit(long assignmentId, SubmissionInput input) {
        Assignment assignment = get(assignments, assignmentId, "Задание");
        User student = requireRole(users, input.studentId(), Role.STUDENT);
        long courseId = assignment.getLesson().getModule().getCourse().getId();
        requireEnrollment(enrollments, courseId, student.getId());
        if (submissions.existsByAssignmentIdAndStudentId(assignmentId, student.getId())) {
            throw PlatformException.conflict("Решение уже отправлено");
        }
        Instant now = Instant.now();
        if (now.isAfter(assignment.getDueAt())) {
            throw PlatformException.conflict("Срок сдачи задания истёк");
        }
        Submission submission = new Submission();
        submission.setAssignment(assignment);
        submission.setStudent(student);
        submission.setContent(input.content());
        submission.setSubmittedAt(now);
        return submissionView(submissions.save(submission));
    }

    public SubmissionView grade(long submissionId, GradeInput input) {
        Submission submission = get(submissions, submissionId, "Решение");
        User teacher = requireRole(users, input.teacherId(), Role.TEACHER);
        Assignment assignment = submission.getAssignment();
        if (!assignment.getLesson().getModule().getCourse().getTeacher().getId().equals(teacher.getId())) {
            throw PlatformException.forbidden("Решение проверяет преподаватель этого курса");
        }
        if (input.score() < 0 || input.score() > assignment.getMaxScore()) {
            throw PlatformException.invalid("Балл должен быть от 0 до " + assignment.getMaxScore());
        }
        submission.setScore(input.score());
        submission.setFeedback(input.feedback());
        return submissionView(submission);
    }

    @Transactional(readOnly = true)
    public List<SubmissionView> assignmentSubmissions(long id) {
        get(assignments, id, "Задание");
        return submissions.findAllByAssignmentIdOrderById(id).stream().map(LearningService::submissionView).toList();
    }

    @Transactional(readOnly = true)
    public List<SubmissionView> studentSubmissions(long id) {
        requireRole(users, id, Role.STUDENT);
        return submissions.findAllByStudentIdOrderById(id).stream().map(LearningService::submissionView).toList();
    }

    public ReviewView addReview(long courseId, ReviewInput input) {
        Course course = get(courses, courseId, "Курс");
        User student = requireRole(users, input.studentId(), Role.STUDENT);
        requireEnrollment(enrollments, courseId, student.getId());
        CourseReview review = new CourseReview();
        review.setCourse(course);
        review.setStudent(student);
        review.setRating(input.rating());
        review.setComment(input.comment());
        review.setCreatedAt(Instant.now());
        return reviewView(reviews.save(review));
    }

    @Transactional(readOnly = true)
    public List<ReviewView> reviews(long courseId) {
        get(courses, courseId, "Курс");
        return reviews.findAllByCourseIdOrderById(courseId).stream().map(LearningService::reviewView).toList();
    }

    private Enrollment findEnrollment(long courseId, long studentId) {
        return enrollments.findByCourseIdAndStudentId(courseId, studentId)
                .orElseThrow(() -> PlatformException.missing("Запись студента на курс", studentId));
    }

    static void requireEnrollment(EnrollmentRepository enrollments, long courseId, long studentId) {
        if (!enrollments.existsByCourseIdAndStudentId(courseId, studentId)) {
            throw PlatformException.forbidden("Сначала запишитесь на курс");
        }
    }

    private static EnrollmentView enrollmentView(Enrollment enrollment) {
        return new EnrollmentView(enrollment.getId(), new Named(enrollment.getStudent().getId(), enrollment.getStudent().getName()),
                new Named(enrollment.getCourse().getId(), enrollment.getCourse().getTitle()),
                enrollment.getEnrolledAt(), enrollment.getStatus());
    }

    private static AssignmentView assignmentView(Assignment a) {
        return new AssignmentView(a.getId(), a.getLesson().getId(), a.getTitle(), a.getDescription(), a.getDueAt(), a.getMaxScore());
    }

    private static SubmissionView submissionView(Submission s) {
        return new SubmissionView(s.getId(), s.getAssignment().getId(), s.getStudent().getId(),
                s.getSubmittedAt(), s.getContent(), s.getScore(), s.getFeedback());
    }

    private static ReviewView reviewView(CourseReview r) {
        return new ReviewView(r.getId(), new Named(r.getStudent().getId(), r.getStudent().getName()),
                r.getRating(), r.getComment(), r.getCreatedAt());
    }
}

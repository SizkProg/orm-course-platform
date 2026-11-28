package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import ru.courseplatform.entity.Submission;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    boolean existsByAssignmentIdAndStudentId(long assignmentId, long studentId);
    List<Submission> findAllByAssignmentIdOrderById(long assignmentId);
    List<Submission> findAllByStudentIdOrderById(long studentId);
    boolean existsByAssignmentLessonModuleCourseId(long courseId);
}

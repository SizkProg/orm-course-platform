package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import ru.courseplatform.entity.Enrollment;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    boolean existsByCourseIdAndStudentId(long courseId, long studentId);
    Optional<Enrollment> findByCourseIdAndStudentId(long courseId, long studentId);
    List<Enrollment> findAllByCourseIdOrderById(long courseId);
    List<Enrollment> findAllByStudentIdOrderById(long studentId);
    boolean existsByCourseId(long courseId);
}

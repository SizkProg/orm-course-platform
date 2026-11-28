package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import ru.courseplatform.entity.CourseReview;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {
    boolean existsByCourseId(long courseId);
    List<CourseReview> findAllByCourseIdOrderById(long courseId);
}

package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import ru.courseplatform.entity.CourseModule;

public interface CourseModuleRepository extends JpaRepository<CourseModule, Long> {
    List<CourseModule> findAllByCourseIdOrderByPositionAscIdAsc(long courseId);
}

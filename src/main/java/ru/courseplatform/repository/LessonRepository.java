package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import ru.courseplatform.entity.Lesson;

public interface LessonRepository extends JpaRepository<Lesson, Long> {
    List<Lesson> findAllByModuleCourseIdOrderByPositionAscIdAsc(long courseId);
}

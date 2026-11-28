package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import ru.courseplatform.entity.ClassSession;

public interface ClassSessionRepository extends JpaRepository<ClassSession, Long> {
    List<ClassSession> findAllByCourseIdOrderByStartsAt(long courseId);
}

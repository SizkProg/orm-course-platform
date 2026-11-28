package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import ru.courseplatform.entity.Quiz;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    boolean existsByModuleId(long moduleId);
    boolean existsByModuleCourseId(long courseId);
    Optional<Quiz> findByModuleId(long moduleId);
}

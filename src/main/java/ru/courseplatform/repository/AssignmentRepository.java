package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import ru.courseplatform.entity.Assignment;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findAllByLessonModuleCourseIdInOrderByDueAt(Collection<Long> courseIds);
}

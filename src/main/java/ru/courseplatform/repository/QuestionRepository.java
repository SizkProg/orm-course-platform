package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.courseplatform.entity.Question;

public interface QuestionRepository extends JpaRepository<Question, Long> {
}

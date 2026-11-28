package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.courseplatform.entity.AnswerOption;

public interface AnswerOptionRepository extends JpaRepository<AnswerOption, Long> {
}

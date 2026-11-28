package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.courseplatform.entity.LessonMaterial;

public interface LessonMaterialRepository extends JpaRepository<LessonMaterial, Long> {
}

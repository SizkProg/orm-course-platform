package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.courseplatform.entity.Tag;

public interface TagRepository extends JpaRepository<Tag, Long> {
}

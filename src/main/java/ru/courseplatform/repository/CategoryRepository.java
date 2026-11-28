package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.courseplatform.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {
}

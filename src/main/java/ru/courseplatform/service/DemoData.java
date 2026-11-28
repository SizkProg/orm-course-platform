package ru.courseplatform.service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.courseplatform.entity.QuestionType;
import ru.courseplatform.entity.Role;
import ru.courseplatform.repository.UserRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static ru.courseplatform.service.Models.*;

@Component
@ConditionalOnProperty(name = "platform.demo", havingValue = "true")
public class DemoData implements CommandLineRunner {
    private final UserRepository users;
    private final CatalogService catalog;
    private final LearningService learning;
    private final QuizService quizzes;

    public DemoData(UserRepository users, CatalogService catalog, LearningService learning, QuizService quizzes) {
        this.users = users;
        this.catalog = catalog;
        this.learning = learning;
        this.quizzes = quizzes;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() != 0) {
            return;
        }
        Instant now = Instant.now();
        long teacher = catalog.createUser(new UserInput("Анна Орлова", "teacher@example.test", Role.TEACHER)).id();
        long student = catalog.createUser(new UserInput("Илья Ким", "student@example.test", Role.STUDENT)).id();
        long category = catalog.createCategory(new NameInput("Разработка ПО")).id();
        long tag = catalog.createTag(new NameInput("Hibernate")).id();
        long course = catalog.createCourse(new CourseInput("Практика ORM и Hibernate",
                "Сущности, связи и запросы на примере учебной платформы.", category, teacher, Set.of(tag))).id();
        long module = catalog.addModule(course, new ModuleInput("От Java-класса до таблицы", 1)).id();
        long lesson = catalog.addLesson(module, new LessonInput("Сущности и первичные ключи",
                "Аннотация @Entity объявляет сущность. Аннотация @Id помечает её первичный ключ.", 1)).id();
        catalog.addMaterial(lesson, new MaterialInput("Спецификация Jakarta Persistence",
                "https://jakarta.ee/specifications/persistence/3.2/"));
        catalog.addSession(course, new SessionInput("Разбор связей JPA", now.plus(Duration.ofDays(2)),
                now.plus(Duration.ofDays(2)).plus(Duration.ofHours(1)), null));
        learning.enroll(course, student);
        learning.addAssignment(lesson, new AssignmentInput("Спроектировать модель курса",
                "Опишите связь курса с модулями и укажите владельца связи.", now.plus(Duration.ofDays(14)), 10));
        quizzes.create(module, new QuizInput("Проверка по JPA", List.of(
                new QuestionInput("Какая аннотация отмечает сущность?", QuestionType.SINGLE_CHOICE,
                        List.of(new OptionInput("@Entity", true), new OptionInput("@Table", false))))));
    }
}

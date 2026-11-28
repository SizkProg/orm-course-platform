package ru.courseplatform.service;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.courseplatform.entity.*;
import ru.courseplatform.repository.*;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static ru.courseplatform.service.Models.*;

@Service
@Transactional
public class CatalogService {
    private final UserRepository users;
    private final CategoryRepository categories;
    private final TagRepository tags;
    private final CourseRepository courses;
    private final CourseModuleRepository modules;
    private final LessonRepository lessons;
    private final LessonMaterialRepository materials;
    private final ClassSessionRepository sessions;
    private final EnrollmentRepository enrollments;
    private final SubmissionRepository submissions;
    private final QuizRepository quizzes;
    private final CourseReviewRepository reviews;

    public CatalogService(UserRepository users, CategoryRepository categories, TagRepository tags,
                          CourseRepository courses, CourseModuleRepository modules, LessonRepository lessons,
                          LessonMaterialRepository materials, ClassSessionRepository sessions,
                          EnrollmentRepository enrollments, SubmissionRepository submissions,
                          QuizRepository quizzes, CourseReviewRepository reviews) {
        this.users = users;
        this.categories = categories;
        this.tags = tags;
        this.courses = courses;
        this.modules = modules;
        this.lessons = lessons;
        this.materials = materials;
        this.sessions = sessions;
        this.enrollments = enrollments;
        this.submissions = submissions;
        this.quizzes = quizzes;
        this.reviews = reviews;
    }

    public UserView createUser(UserInput input) {
        String email = input.email().strip().toLowerCase(Locale.ROOT);
        if (users.findByEmail(email).isPresent()) {
            throw PlatformException.conflict("Пользователь с таким email уже существует");
        }
        User user = new User();
        user.setName(input.name().strip());
        user.setEmail(email);
        user.setRole(input.role());
        return userView(users.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserView> users() {
        return users.findAll(Sort.by("id")).stream().map(CatalogService::userView).toList();
    }

    public Named createCategory(NameInput input) {
        Category category = new Category();
        category.setName(input.name().strip());
        categories.save(category);
        return new Named(category.getId(), category.getName());
    }

    @Transactional(readOnly = true)
    public List<Named> categories() {
        return categories.findAll(Sort.by("name")).stream().map(c -> new Named(c.getId(), c.getName())).toList();
    }

    public Named createTag(NameInput input) {
        Tag tag = new Tag();
        tag.setName(input.name().strip());
        tags.save(tag);
        return new Named(tag.getId(), tag.getName());
    }

    @Transactional(readOnly = true)
    public List<Named> tags() {
        return tags.findAll(Sort.by("name")).stream().map(t -> new Named(t.getId(), t.getName())).toList();
    }

    public CourseSummary createCourse(CourseInput input) {
        Course course = new Course();
        applyCourse(course, input);
        return summary(courses.save(course));
    }

    public CourseSummary updateCourse(long id, CourseInput input) {
        Course course = get(courses, id, "Курс");
        applyCourse(course, input);
        return summary(course);
    }

    public void deleteCourse(long id) {
        Course course = get(courses, id, "Курс");
        if (enrollments.existsByCourseId(id) || submissions.existsByAssignmentLessonModuleCourseId(id)
                || quizzes.existsByModuleCourseId(id) || reviews.existsByCourseId(id)) {
            throw PlatformException.conflict("У курса есть записи, решения, тесты или отзывы");
        }
        courses.delete(course);
    }

    @Transactional(readOnly = true)
    public List<CourseSummary> courses() {
        return courses.findAll(Sort.by("id")).stream().map(CatalogService::summary).toList();
    }

    @Transactional(readOnly = true)
    public CourseView course(long id) {
        Course course = courses.findDetailedById(id).orElseThrow(() -> PlatformException.missing("Курс", id));
        Map<Long, List<LessonView>> byModule = lessons.findAllByModuleCourseIdOrderByPositionAscIdAsc(id)
                .stream().collect(Collectors.groupingBy(l -> l.getModule().getId(),
                        Collectors.mapping(CatalogService::lessonView, Collectors.toList())));
        List<ModuleView> moduleViews = modules.findAllByCourseIdOrderByPositionAscIdAsc(id).stream()
                .map(m -> moduleView(m, byModule.getOrDefault(m.getId(), List.of()))).toList();
        List<Named> tagViews = course.getTags().stream().map(t -> new Named(t.getId(), t.getName()))
                .sorted(java.util.Comparator.comparing(Named::name)).toList();
        return new CourseView(summary(course), tagViews, moduleViews);
    }

    public ModuleView addModule(long courseId, ModuleInput input) {
        CourseModule module = new CourseModule();
        module.setCourse(get(courses, courseId, "Курс"));
        module.setTitle(input.title().strip());
        module.setPosition(input.position());
        return moduleView(modules.save(module), List.of());
    }

    public LessonView addLesson(long moduleId, LessonInput input) {
        Lesson lesson = new Lesson();
        lesson.setModule(get(modules, moduleId, "Модуль"));
        lesson.setTitle(input.title().strip());
        lesson.setContent(input.content());
        lesson.setPosition(input.position());
        return lessonView(lessons.save(lesson));
    }

    public MaterialView addMaterial(long lessonId, MaterialInput input) {
        LessonMaterial material = new LessonMaterial();
        material.setLesson(get(lessons, lessonId, "Урок"));
        material.setTitle(input.title().strip());
        material.setUrl(webUrl(input.url()));
        return materialView(materials.save(material));
    }

    @Transactional(readOnly = true)
    public List<MaterialView> lessonMaterials(long lessonId) {
        return get(lessons, lessonId, "Урок").getMaterials().stream().map(CatalogService::materialView).toList();
    }

    public SessionView addSession(long courseId, SessionInput input) {
        if (!input.endsAt().isAfter(input.startsAt())) {
            throw PlatformException.invalid("Занятие должно закончиться позже начала");
        }
        ClassSession session = new ClassSession();
        session.setCourse(get(courses, courseId, "Курс"));
        session.setTitle(input.title().strip());
        session.setStartsAt(input.startsAt());
        session.setEndsAt(input.endsAt());
        session.setMeetingUrl(input.meetingUrl() == null ? null : webUrl(input.meetingUrl()));
        return sessionView(sessions.save(session));
    }

    @Transactional(readOnly = true)
    public List<SessionView> schedule(long courseId) {
        get(courses, courseId, "Курс");
        return sessions.findAllByCourseIdOrderByStartsAt(courseId).stream().map(CatalogService::sessionView).toList();
    }

    private void applyCourse(Course course, CourseInput input) {
        course.setTitle(input.title().strip());
        course.setDescription(input.description());
        course.setCategory(get(categories, input.categoryId(), "Категория"));
        course.setTeacher(requireRole(users, input.teacherId(), Role.TEACHER));
        Set<Long> ids = input.tagIds() == null ? Set.of() : input.tagIds();
        List<Tag> selected = tags.findAllById(ids);
        if (selected.size() != ids.size()) {
            throw PlatformException.invalid("Среди указанных тегов есть неизвестный ID");
        }
        course.getTags().clear();
        course.getTags().addAll(selected);
    }

    static <T> T get(JpaRepository<T, Long> repository, long id, String name) {
        return repository.findById(id).orElseThrow(() -> PlatformException.missing(name, id));
    }

    static User requireRole(UserRepository users, long id, Role role) {
        User user = get(users, id, "Пользователь");
        if (user.getRole() != role) {
            throw PlatformException.invalid("Требуется пользователь с ролью " + role);
        }
        return user;
    }

    private static String webUrl(String value) {
        try {
            java.net.URI uri = java.net.URI.create(value);
            if (uri.getHost() != null && ("https".equalsIgnoreCase(uri.getScheme())
                    || "http".equalsIgnoreCase(uri.getScheme()))) {
                return uri.toString();
            }
        } catch (IllegalArgumentException ignored) {
            // Ошибка формата обрабатывается так же, как неподдерживаемая схема.
        }
        throw PlatformException.invalid("Укажите корректный URL с http или https");
    }

    private static UserView userView(User user) {
        return new UserView(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }

    private static CourseSummary summary(Course course) {
        return new CourseSummary(course.getId(), course.getTitle(), course.getDescription(),
                new Named(course.getCategory().getId(), course.getCategory().getName()),
                new Named(course.getTeacher().getId(), course.getTeacher().getName()));
    }

    private static ModuleView moduleView(CourseModule module, List<LessonView> lessons) {
        return new ModuleView(module.getId(), module.getTitle(), module.getPosition(), lessons);
    }

    private static LessonView lessonView(Lesson lesson) {
        return new LessonView(lesson.getId(), lesson.getTitle(), lesson.getContent(), lesson.getPosition());
    }

    private static MaterialView materialView(LessonMaterial material) {
        return new MaterialView(material.getId(), material.getTitle(), material.getUrl());
    }

    private static SessionView sessionView(ClassSession session) {
        return new SessionView(session.getId(), session.getTitle(), session.getStartsAt(), session.getEndsAt(), session.getMeetingUrl());
    }
}

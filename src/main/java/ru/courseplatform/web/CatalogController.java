package ru.courseplatform.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.courseplatform.service.CatalogService;
import java.util.List;

import static ru.courseplatform.service.Models.*;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private final CatalogService service;

    public CatalogController(CatalogService service) {
        this.service = service;
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserView createUser(@Valid @RequestBody UserInput input) {
        return service.createUser(input);
    }

    @GetMapping("/users")
    public List<UserView> users() {
        return service.users();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public Named createCategory(@Valid @RequestBody NameInput input) {
        return service.createCategory(input);
    }

    @GetMapping("/categories")
    public List<Named> categories() {
        return service.categories();
    }

    @PostMapping("/tags")
    @ResponseStatus(HttpStatus.CREATED)
    public Named createTag(@Valid @RequestBody NameInput input) {
        return service.createTag(input);
    }

    @GetMapping("/tags")
    public List<Named> tags() {
        return service.tags();
    }

    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseSummary createCourse(@Valid @RequestBody CourseInput input) {
        return service.createCourse(input);
    }

    @PutMapping("/courses/{id}")
    public CourseSummary updateCourse(@PathVariable @Positive long id, @Valid @RequestBody CourseInput input) {
        return service.updateCourse(id, input);
    }

    @DeleteMapping("/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourse(@PathVariable @Positive long id) {
        service.deleteCourse(id);
    }

    @GetMapping("/courses")
    public List<CourseSummary> courses() {
        return service.courses();
    }

    @GetMapping("/courses/{id}")
    public CourseView course(@PathVariable @Positive long id) {
        return service.course(id);
    }

    @PostMapping("/courses/{id}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    public ModuleView addModule(@PathVariable @Positive long id, @Valid @RequestBody ModuleInput input) {
        return service.addModule(id, input);
    }

    @PostMapping("/modules/{id}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public LessonView addLesson(@PathVariable @Positive long id, @Valid @RequestBody LessonInput input) {
        return service.addLesson(id, input);
    }

    @PostMapping("/lessons/{id}/materials")
    @ResponseStatus(HttpStatus.CREATED)
    public MaterialView addMaterial(@PathVariable @Positive long id, @Valid @RequestBody MaterialInput input) {
        return service.addMaterial(id, input);
    }

    @GetMapping("/lessons/{id}/materials")
    public List<MaterialView> lessonMaterials(@PathVariable @Positive long id) {
        return service.lessonMaterials(id);
    }

    @PostMapping("/courses/{id}/schedule")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionView addSession(@PathVariable @Positive long id, @Valid @RequestBody SessionInput input) {
        return service.addSession(id, input);
    }

    @GetMapping("/courses/{id}/schedule")
    public List<SessionView> schedule(@PathVariable @Positive long id) {
        return service.schedule(id);
    }
}

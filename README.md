# Практикум ORM и Hibernate

Небольшая учебная платформа на Java 17, Spring Boot, Spring Data JPA и PostgreSQL. В ней есть курсы с модулями и уроками, расписание, домашние задания и тесты. Студенческий экран находится на главной странице. Управление каталогом и оценивание доступны через REST API.

## Запуск

Понадобится Docker с Compose. В корне репозитория создайте файл `.env` и задайте пароль локальной БД.

```dotenv
DB_PASSWORD=замените-на-свой-пароль
```

```bash
docker compose up --build
```

Откройте [http://localhost:8080](http://localhost:8080). Если порт занят, задайте `APP_PORT` в `.env`. В пустой базе создаются демонстрационный преподаватель, студент, курс, занятие, урок, задание и тест. Демо-студент уже записан на курс. На странице можно открыть материал урока, отправить решение и пройти тест. Для чистой базы отключите предзаполнение переменной `PLATFORM_DEMO=false`.

Для запуска без Compose нужны JDK 17+, Maven 3.6.3+ и PostgreSQL. Создайте отдельную базу и назначьте пользователю право создавать таблицы в её схеме. Передайте `DB_URL` (например, `jdbc:postgresql://localhost:5432/course_platform`), `DB_USER`, `DB_PASSWORD`. Затем выполните `mvn spring-boot:run`. Чтобы включить демоданные, задайте `PLATFORM_DEMO=true`. Профиль `dev` создаёт и обновляет схему через Hibernate.

Это локальный учебный сервис. Аутентификация и управление доступом на уровне HTTP отсутствуют. Для демонстрации пользователь выбирается по ID, а бизнес-логика проверяет роль, запись на курс и преподавателя, который выставляет оценку. В Docker приложение слушает только локальный интерфейс хоста.

## Модель и слои

| Область | Сущности и связи |
|---|---|
| Пользователи | `User` хранит роль и уникальный email. `Profile` связан с пользователем один к одному. |
| Курсы | `Course` относится к `Category` и преподавателю. `Tag` связан с курсами через таблицу `course_tags`. |
| Запись и расписание | `Enrollment` связывает студента и курс, хранит статус и дату. `ClassSession` хранит время занятия. `CourseReview` хранит отзыв студента. |
| Контент | `CourseModule`, `Lesson` и `LessonMaterial` образуют структуру курса. `Assignment` привязан к уроку, `Submission` — к заданию и студенту. |
| Тестирование | `Quiz` связан с модулем один к одному. В тесте есть `Question` и `AnswerOption`. `QuizSubmission` хранит результат каждой попытки. |

В `entity` лежат 17 сущностей, в `repository` — интерфейсы Spring Data JPA с CRUD для каждой из них. Сервисы `CatalogService`, `LearningService` и `QuizService` управляют транзакциями и передают контроллерам DTO. Ограничения уникальности в БД защищают от повторной записи на курс и повторной сдачи одной работы.

Коллекции загружаются лениво, `open-in-view` выключен. Для карточки курса сервис загружает преподавателя, категорию и теги через `@EntityGraph`, а модули и уроки — двумя отдельными запросами, после чего собирает DTO внутри транзакции. Один из тестов показывает `LazyInitializationException` при чтении коллекции уже отсоединённой сущности. Удаление курса каскадно удаляет его контент и расписание, если у курса нет записей, решений, тестов или отзывов.

## API

Все пути начинаются с `/api`. Создание возвращает `201`, удаление — `204`. Ошибки возвращаются как `application/problem+json`. Коды `400`, `403`, `404` и `409` обозначают соответственно неверные данные, нарушение правила доступа, неизвестный ID и конфликт состояния.

| Метод | Путь | Тело, если требуется |
|---|---|---|
| POST | `/users` | `UserInput` |
| GET | `/users` | — |
| POST | `/categories` | `NameInput` |
| GET | `/categories` | — |
| POST | `/tags` | `NameInput` |
| GET | `/tags` | — |
| POST | `/courses` | `CourseInput` |
| PUT | `/courses/{id}` | `CourseInput` |
| DELETE | `/courses/{id}` | — |
| GET | `/courses` | — |
| GET | `/courses/{id}` | — |
| POST | `/courses/{id}/modules` | `ModuleInput` |
| POST | `/modules/{id}/lessons` | `LessonInput` |
| POST | `/lessons/{id}/materials` | `MaterialInput` |
| GET | `/lessons/{id}/materials` | — |
| POST | `/courses/{id}/schedule` | `SessionInput` |
| GET | `/courses/{id}/schedule` | — |
| POST | `/courses/{id}/enroll?user={studentId}` | — |
| DELETE | `/courses/{id}/enroll?user={studentId}` | — |
| PATCH | `/courses/{id}/enroll?user={studentId}` | `EnrollmentUpdate` |
| GET | `/courses/{id}/enrollments` | — |
| GET | `/users/{id}/enrollments` | — |
| POST | `/lessons/{id}/assignments` | `AssignmentInput` |
| GET | `/lessons/{id}/assignments` | — |
| GET | `/users/{id}/assignments` | — |
| POST | `/assignments/{id}/submit` | `SubmissionInput` |
| PATCH | `/submissions/{id}/grade` | `GradeInput` |
| GET | `/assignments/{id}/submissions` | — |
| GET | `/users/{id}/submissions` | — |
| GET | `/courses/{id}/reviews` | — |
| POST | `/courses/{id}/reviews` | `ReviewInput` |
| POST | `/modules/{id}/quiz` | `QuizInput` |
| GET | `/quizzes/{id}` | — |
| POST | `/quizzes/{id}/attempts` | `QuizAttempt` |
| GET | `/quizzes/{id}/attempts` | — |
| GET | `/users/{id}/quiz-results` | — |
| GET | `/modules/{id}/quiz` | — |

### Пример сценария

1. Создайте преподавателя и студента через `POST /api/users`, передав `name`, `email` и `role` (`TEACHER` или `STUDENT`). Создайте категорию через `POST /api/categories` с полем `name`.
2. Отправьте на `POST /api/courses` JSON вида `{"title":"ORM","description":"Связи JPA","categoryId":1,"teacherId":1,"tagIds":[]}`. Подставьте полученные ID. Создайте модуль с `title` и `position`, затем урок с `title`, `content` и `position`.
3. Запишите студента на курс. Создайте задание с `title`, `description`, `dueAt` (будущее время в ISO-8601) и `maxScore`. На `/api/assignments/{id}/submit` отправьте `{"studentId":2,"content":"Модуль хранит внешний ключ."}`. Для оценки передайте `teacherId`, `score` и `feedback` на `/api/submissions/{id}/grade`.
4. Создайте тест на `/api/modules/{id}/quiz` с `title` и массивом `questions`. В вопросе укажите `text`, `type` (`SINGLE_CHOICE` или `MULTIPLE_CHOICE`) и `options` с полями `text` и `correct`. Получите ID вопросов и вариантов из ответа API. В JSON попытки вида `{"studentId":2,"answers":{"1":[2],"3":[4,5]}}` ключи — ID вопросов, значения — списки ID выбранных вариантов. Балл начисляется за точное совпадение набора вариантов.
5. Для занятия задайте `title`, `startsAt`, `endsAt` и опциональный `meetingUrl`. Начало и конец передаются в ISO-8601. Посмотрите результат в расписании курса.

## Тесты

```bash
mvn verify
```

По умолчанию тестовый профиль использует H2 в памяти. Для проверки на PostgreSQL укажите `TEST_DB_URL`, `TEST_DB_USER`, `TEST_DB_PASSWORD` отдельной тестовой базы. Профиль создаёт и удаляет свои таблицы при запуске, поэтому для него нужна выделенная база без рабочих данных. Такой же прогон на PostgreSQL 17 выполняет GitHub Actions.

Интеграционные тесты поднимают контекст Spring и проверяют связи и каскады, запись и отписку, создание и оценку работ, результаты тестов, расписание и ответы REST. Модульные тесты проверяют правила подсчёта баллов.

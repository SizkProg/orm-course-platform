const student = document.querySelector('#student');
const panel = document.querySelector('#course');
const navigation = document.querySelector('#courses');
const statusLine = document.querySelector('#status');
let activeCourse;

const node = (tag, text) => {
    const result = document.createElement(tag);
    if (text !== undefined) result.textContent = text;
    return result;
};

async function api(path, body, method = body === undefined ? 'GET' : 'POST') {
    const response = await fetch('/api' + path, {
        method,
        headers: body === undefined ? {} : { 'Content-Type': 'application/json' },
        body: body === undefined ? undefined : JSON.stringify(body)
    });
    if (!response.ok) {
        const problem = await response.json().catch(() => ({}));
        const error = new Error(problem.detail || 'Ошибка запроса (' + response.status + ')');
        error.status = response.status;
        throw error;
    }
    return response.status === 204 ? null : response.json();
}

function message(text, error = false) {
    statusLine.textContent = text;
    statusLine.classList.toggle('error', error);
}

function button(text, action) {
    const control = node('button', text);
    control.type = 'button';
    control.addEventListener('click', async () => {
        message('');
        control.disabled = true;
        try { await action(); }
        catch (error) { message(error.message, true); }
        finally { control.disabled = false; }
    });
    return control;
}

function selectedStudent() {
    if (!student.value) throw new Error('Выберите студента.');
    return Number(student.value);
}

function quizForm(quiz) {
    const form = node('section');
    form.append(node('h3', quiz.title));
    for (const question of quiz.questions) {
        const group = node('fieldset');
        group.append(node('legend', question.text));
        for (const option of question.options) {
            const label = node('label');
            const input = node('input');
            input.type = question.type === 'MULTIPLE_CHOICE' ? 'checkbox' : 'radio';
            input.name = String(question.id);
            input.value = String(option.id);
            label.append(input, ' ' + option.name);
            group.append(label);
        }
        form.append(group);
    }
    const result = node('p');
    result.setAttribute('aria-live', 'polite');
    form.append(button('Отправить ответы', async () => {
        const answers = {};
        form.querySelectorAll('input:checked').forEach(input => {
            (answers[input.name] ??= []).push(Number(input.value));
        });
        const saved = await api('/quizzes/' + quiz.id + '/attempts', { studentId: selectedStudent(), answers });
        result.textContent = 'Результат: ' + saved.score + ' из ' + saved.maxScore;
    }), result);
    return form;
}

function lessonView(lesson) {
    const details = node('details');
    const list = node('div');
    details.append(node('summary', lesson.title), node('p', lesson.content),
        button('Материалы и задания', async () => {
            const path = '/lessons/' + lesson.id;
            const [materials, assignments] = await Promise.all([api(path + '/materials'), api(path + '/assignments')]);
            list.replaceChildren();
            for (const material of materials) {
                const line = node('p');
                const link = node('a', material.title);
                link.href = material.url;
                line.append(link);
                list.append(line);
            }
            for (const assignment of assignments) {
                const work = node('article');
                const answer = node('textarea');
                answer.setAttribute('aria-label', 'Решение: ' + assignment.title);
                answer.maxLength = 10000;
                work.append(node('strong', assignment.title), node('p', assignment.description),
                    node('p', 'Сдать до ' + new Date(assignment.dueAt).toLocaleString('ru-RU')),
                    answer, button('Отправить решение', async () => {
                        await api('/assignments/' + assignment.id + '/submit',
                            { studentId: selectedStudent(), content: answer.value });
                        answer.value = '';
                        message('Решение отправлено.');
                    }));
                list.append(work);
            }
            if (!materials.length && !assignments.length) list.append(node('p', 'Материалов и заданий пока нет.'));
        }), list);
    return details;
}

async function showCourse(id, link) {
    activeCourse = id;
    const path = '/courses/' + id;
    const [detail, schedule] = await Promise.all([api(path), api(path + '/schedule')]);
    if (activeCourse !== id) return;
    for (const item of navigation.children) item.setAttribute('aria-current', String(item === link));
    const info = detail.course;
    const dates = node('ul');
    for (const session of schedule) {
        dates.append(node('li', new Date(session.startsAt).toLocaleString('ru-RU') + ' — ' + session.title));
    }
    panel.replaceChildren(node('h2', info.title), node('p', info.description || ''),
        node('p', info.category.name + ' · ' + info.teacher.name),
        button('Записаться', async () => {
            await api(path + '/enroll?user=' + selectedStudent(), undefined, 'POST');
            message('Студент записан.');
        }),
        node('h3', 'Расписание'), schedule.length ? dates : node('p', 'Занятий пока нет.'),
        node('h3', 'Модули'));
    for (const module of detail.modules) {
        const block = node('article');
        const test = node('div');
        block.append(node('h3', module.title), ...module.lessons.map(lessonView),
            button('Открыть тест модуля', async () => {
                try { test.replaceChildren(quizForm(await api('/modules/' + module.id + '/quiz'))); }
                catch (error) {
                    if (error.status === 404) throw new Error('Для этого модуля пока нет теста.');
                    throw error;
                }
            }), test);
        panel.append(block);
    }
}

async function start() {
    const [users, courses] = await Promise.all([api('/users'), api('/courses')]);
    for (const user of users.filter(user => user.role === 'STUDENT')) {
        const option = node('option', user.name);
        option.value = String(user.id);
        student.append(option);
    }
    if (student.options.length === 2) student.selectedIndex = 1;
    for (const course of courses) {
        const link = button(course.title, () => showCourse(course.id, link));
        navigation.append(link);
    }
    if (courses.length === 1) await showCourse(courses[0].id, navigation.firstElementChild);
    if (!courses.length) message('Курсов пока нет. Добавьте курс через API или включите демоданные.');
}

start().catch(error => message(error.message, true));

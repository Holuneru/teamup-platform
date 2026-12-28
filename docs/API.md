# REST API TeamUp

Базовый префикс: `/api`. Backend по умолчанию слушает `http://localhost:8080`.

## Аутентификация

Все маршруты, кроме `/api/auth/**` и `/uploads/**`, требуют заголовок:

```http
Authorization: Bearer <jwt>
```

JWT подписывается секретом `app.jwt.secret` из конфигурации backend и действует 24 часа.

### POST /api/auth/register

Создаёт пользователя. Ответ `201 Created`.

Тело запроса:

| Поле | Тип | Обязательно |
|---|---|---|
| `firstName` | string | да |
| `lastName` | string | да |
| `email` | string | да |
| `password` | string | да |
| `university` | string | нет |
| `course` | integer | нет |
| `about` | string | нет |
| `telegram` | string | нет |
| `github` | string | нет |
| `avatarUrl` | string | нет |

Ответ — `UserResponse`.

### POST /api/auth/login

Тело: `email`, `password`. Ответ — `LoginResponse` с JWT.

### POST /api/auth/logout

Ответ `204 No Content`. JWT хранится на клиенте, поэтому сервер только подтверждает выход.

---

## Пользователи и навыки

### GET /api/users

Список пользователей. Необязательные query-параметры: `university`, `skill`, `role`, `format`.

### GET /api/users/search?query=...

Поиск пользователей по строке.

### GET /api/users/{id}

Профиль пользователя по идентификатору.

### GET /api/users/me

Профиль текущего пользователя.

### PUT /api/users/me

Обновляет профиль текущего пользователя.

Тело: `firstName`, `lastName`, `university`, `course`, `about`, `telegram`, `github`, `lookingForTeam`, `participationFormat`.

### POST /api/users/me/avatar

Загружает аватар. `multipart/form-data`, поле `file`. Ответ — строка с URL аватара.

### PUT /api/users/{userId}/skills

Заменяет набор навыков пользователя. Тело: `{ "skillIds": [1, 2, 3] }`. Возвращает список `SkillResponse`.

### GET /api/skills

Список всех навыков.

### POST /api/skills

Создаёт навык. Тело: `{ "name": "Java" }`. Ответ `201 Created`.

---

## Резюме

Личное резюме пользователя. Одно на аккаунт. Доступно только владельцу: резюме не показывается в профиле и не попадает в публичные выдачи. Статусы: `DRAFT` (черновик) и `PUBLISHED` (опубликовано).

### GET /api/resume/me

Резюме текущего пользователя. Если резюме ещё не создано — `404 Not Found`.

### PUT /api/resume/me

Создаёт или полностью обновляет резюме. Ответ — `ResumeResponse`. Сохранение не меняет статус публикации.

Тело запроса:

| Поле | Тип | Обязательно |
|---|---|---|
| `desiredRole` | string, до 140 | нет (нужно для публикации) |
| `summary` | string, до 2000 | нет (нужно для публикации) |
| `participationFormat` | `ONLINE` / `OFFLINE` / `BOTH` | нет |
| `availability` | string, до 140 | нет |
| `githubUrl` | string, до 300 | нет |
| `portfolioUrl` | string, до 300 | нет |
| `skillIds` | array of Long | нет |
| `experiences` | array | нет |
| `projects` | array | нет |
| `education` | array | нет |

Элемент `experiences`: `organization` (обязательно, до 140), `position` (обязательно, до 140), `startPeriod` (обязательно, `ГГГГ-ММ`), `endPeriod` (`ГГГГ-ММ`, пусто — по настоящее время), `description` (до 1000).

Элемент `projects`: `title` (обязательно, до 140), `link` (до 300), `role` (до 140), `description` (до 1000).

Элемент `education`: `institution` (обязательно, до 140), `program` (до 140), `startPeriod` и `endPeriod` (`ГГГГ-ММ`), `description` (до 1000).

Дочерние списки заменяются целиком: переданный набор становится итоговым, пустой массив очищает раздел. Строки обрезаются по краям, пустые значения сохраняются как `null`.

### DELETE /api/resume/me

Удаляет резюме вместе с дочерними разделами. Ответ `204 No Content`.

### POST /api/resume/me/publish

Публикует резюме: статус становится `PUBLISHED`. Требует заполненных `desiredRole` и `summary`, иначе `400` с сообщением.

### POST /api/resume/me/unpublish

Снимает резюме с публикации: статус становится `DRAFT`.

---

## Проекты

### GET /api/projects

Список проектов. Необязательные query-параметры: `query`, `skill`.

### GET /api/projects/{id}

Карточка проекта.

### POST /api/projects

Создаёт проект. Ответ `201 Created`.

Тело: `title`, `description`, `requiredSkillIds`. Владельцем становится текущий пользователь; поле `ownerId` в запросе игнорируется.

### PUT /api/projects/{id}

Обновляет проект. Доступно владельцу.

Тело как у создания: `title`, `description`, `requiredSkillIds`. Навыки заменяются выбранным набором (`requiredSkillIds: []` очищает список).

### DELETE /api/projects/{id}

Удаляет проект вместе с участниками, сообщениями, задачами, комментариями задач и вакансиями. Доступно владельцу. Ответ `204 No Content`.

### GET /api/projects/my

Проекты, которыми владеет текущий пользователь.

### GET /api/projects/my/{userId}

Проекты указанного владельца.

### GET /api/projects/participating

Проекты, в которых текущий пользователь состоит участником.

### GET /api/projects/{id}/workspace

Данные рабочего пространства проекта. Доступно владельцу и текущим участникам.

### DELETE /api/projects/{id}/leave

Текущий пользователь покидает проект.

### DELETE /api/projects/{id}/members/{userId}

Исключает участника. Доступно владельцу проекта. Ответ `204 No Content`.

### GET /api/projects/{id}/members

Список участников проекта. Элемент содержит `role` (`MEMBER`) и `position` — отображаемую роль, заданную владельцем.

### PUT /api/projects/{id}/members/{userId}/position

Меняет отображаемую роль участника. Доступно владельцу проекта.

Тело:

```json
{
  "position": "Backend-разработчик"
}
```

Значение обрезается по краям; пустая строка очищает роль (`null`); максимум 100 символов. Ответ — `ProjectMemberResponse` с обновлённым `position`.

---

## Вакансии

Вакансии проекта публикует только владелец. Статусы: `OPEN` (открыта) и `CLOSED` (закрыта).

### GET /api/vacancies?search=&skill=&format=

Каталог открытых вакансий, новые сверху. Доступен любому авторизованному пользователю. Закрытые вакансии в каталог не попадают.

- `search` — поиск по названию и описанию без учёта регистра;
- `skill` — точное совпадение названия навыка без учёта регистра;
- `format` — `ONLINE` / `OFFLINE` / `BOTH`.

### GET /api/vacancies/{id}

Карточка вакансии. Открытая доступна любому авторизованному пользователю. Закрытая доступна только владельцу проекта и его участникам; остальным — `403 Forbidden`.

### GET /api/projects/{projectId}/vacancies

Вакансии проекта, новые сверху. Владелец и участники видят открытые и закрытые вакансии; остальные авторизованные пользователи — только открытые.

### POST /api/projects/{projectId}/vacancies

Создаёт вакансию. Доступно только владельцу проекта. Ответ `201 Created`.

Тело запроса:

```json
{
  "title": "Backend-разработчик",
  "description": "Разрабатываем REST API",
  "participationFormat": "ONLINE",
  "skillIds": [1, 2]
}
```

- `title` — обязательно, до 140 символов, обрезается по краям;
- `description` — необязательно, до 2000 символов, пустая строка сохраняется как `null`;
- `participationFormat` — необязательно: `ONLINE` / `OFFLINE` / `BOTH`;
- `skillIds` — необязательный набор идентификаторов навыков; неизвестный навык даёт `404`.

### PUT /api/vacancies/{id}

Полностью обновляет поля вакансии. Тело как при создании. Доступно только владельцу проекта. Статус вакансии не меняется.

### POST /api/vacancies/{id}/close

Закрывает вакансию: `status` становится `CLOSED`, `closedAt` заполняется. Доступно только владельцу проекта. Повторный вызов для уже закрытой вакансии ничего не меняет.

### POST /api/vacancies/{id}/reopen

Открывает закрытую вакансию: `status` становится `OPEN`, `closedAt` очищается. Доступно только владельцу проекта. Повторный вызов для уже открытой вакансии ничего не меняет.

Отдельного удаления вакансии нет: владелец может отредактировать её, закрыть или открыть заново. Вакансии удаляются только вместе с проектом.

Элемент ответа:

```json
{
  "id": 5,
  "projectId": 3,
  "projectTitle": "TeamUp",
  "createdById": 7,
  "title": "Backend-разработчик",
  "description": "Разрабатываем REST API",
  "participationFormat": "ONLINE",
  "status": "OPEN",
  "skills": [{ "id": 1, "name": "Java" }],
  "createdAt": "2026-12-25T12:00:00",
  "updatedAt": "2026-12-25T12:00:00",
  "closedAt": null
}
```

---

## Заявки

### POST /api/vacancies/{id}/apply

Подаёт отклик на открытую вакансию от имени текущего пользователя. Ответ `201 Created`.

Тело:

```json
{
  "resumeId": 12,
  "coverLetter": "Чем могу быть полезен команде"
}
```

- `resumeId` — обязателен: только собственное опубликованное резюме. К отклику сохраняется снимок резюме, поэтому последующие правки резюме не меняют уже отправленный отклик;
- `coverLetter` — необязательно, до 1000 символов, обрезается по краям; пустая строка сохраняется как `null`;
- вакансия должна существовать и быть открытой (`OPEN`), иначе — `400 Bad Request`;
- владелец проекта и текущие участники не могут откликнуться;
- повторный отклик на ту же вакансию запрещён, пока предыдущий находится в статусе `PENDING`. После `REJECTED` или `REMOVED` можно отправить новый отклик;
- одновременно можно иметь обычную заявку на проект и отклики на разные вакансии этого проекта; при принятии одной заявки остальные активные заявки пользователя в этом проекте переводятся в `REMOVED`.

Владелец проекта получает уведомление `APPLICATION_RECEIVED`. Ответ — элемент заявки в формате ниже.

### POST /api/projects/{projectId}/apply

Подаёт заявку на участие от имени текущего пользователя. Ответ `201 Created`.

Тело (необязательно):

```json
{
  "resumeId": 12,
  "coverLetter": "Чем могу быть полезен команде"
}
```

- `resumeId` — только собственное опубликованное резюме. К заявке сохраняется снимок резюме (`resume` в ответе), поэтому последующие правки резюме не меняют уже отправленный отклик.
- `coverLetter` — до 1000 символов, обрезается по краям; пустая строка сохраняется как `null`.
- Владелец проекта и текущие участники не могут подать заявку.
- Повторная обычная заявка запрещена, пока предыдущая находится в статусе `PENDING`. После `REJECTED` или `REMOVED` можно отправить новую заявку; прежняя запись со снимком сохраняется.
- Одновременно можно иметь отклики на вакансии этого проекта; при принятии одной заявки остальные активные заявки пользователя в этом проекте переводятся в `REMOVED`.

Владелец проекта получает уведомление `APPLICATION_RECEIVED`.

### GET /api/projects/{projectId}/applications?status=...&vacancyId=...

Заявки проекта, новые сверху. Доступно владельцу. Без параметра `status` возвращаются все статусы; `status` принимает `PENDING`, `ACCEPTED`, `REJECTED`, `REMOVED`. `vacancyId` оставляет только отклики на указанную вакансию; параметры можно комбинировать.

Элемент ответа:

```json
{
  "id": 5,
  "projectId": 3,
  "projectTitle": "TeamUp",
  "vacancyId": 5,
  "vacancyTitle": "Backend-разработчик",
  "applicant": { "id": 7, "firstName": "Иван", "lastName": "Иванов", "avatarUrl": null },
  "status": "PENDING",
  "coverLetter": "Чем могу быть полезен команде",
  "resume": {
    "desiredRole": "Backend-разработчик",
    "summary": "Пишу на Java",
    "skills": [{ "name": "Java" }],
    "experiences": [],
    "projects": [],
    "education": [],
    "capturedAt": "2026-11-28T12:00:00"
  },
  "createdAt": "2026-11-28T12:00:00",
  "updatedAt": "2026-11-28T12:00:00"
}
```

`vacancyId` и `vacancyTitle` равны `null` для обычной заявки на проект. `resume` равен `null`, если резюме не прикладывалось. Повреждённый снимок также отдаётся как `null` и не ломает список.

### GET /api/applications/my

Все отклики текущего пользователя, новые сверху. Формат элемента совпадает с ответом выше.

### POST /api/projects/applications/{id}/accept

Принимает заявку. Пользователь становится участником, связанное ожидающее приглашение закрывается. Остальные активные (`PENDING`) заявки этого пользователя в этом проекте переводятся в `REMOVED`. При принятии отклика на вакансию роль участника (`position`) заполняется названием вакансии (до 100 символов); для обычной заявки роль остаётся пустой. Доступно владельцу проекта. Соискатель получает уведомление `APPLICATION_ACCEPTED`. Повторное решение по обработанной заявке отклоняется.

### POST /api/projects/applications/{id}/reject

Отклоняет заявку. Существующее членство не затрагивается. Доступно владельцу проекта. Соискатель получает уведомление `APPLICATION_REJECTED`. Повторное решение по обработанной заявке отклоняется.

### POST /api/applications/{id}/accept

Альтернативный маршрут принятия заявки.

### POST /api/applications/{id}/reject

Альтернативный маршрут отклонения заявки.

### PUT /api/applications/{id}?status=...

Совместимый маршрут смены статуса. `ACCEPTED`/`APPROVED` принимает заявку, остальные значения отклоняют.

### DELETE /api/applications/{id}

Удаляет заявку.

---

## Приглашения

### POST /api/invitations/project/{projectId}/user/{userId}

Приглашает пользователя в проект. Доступно владельцу проекта.

### GET /api/invitations/me

Приглашения текущего пользователя.

### POST /api/invitations/{id}/accept

Принимает приглашение. Создаёт членство, если его ещё нет, и закрывает связанную ожидающую заявку.

### POST /api/invitations/{id}/reject

Отклоняет приглашение.

### GET /api/invitations/status/user/{userId}

Возвращает статусы (`MEMBER`, `PENDING`, `ACCEPTED`, `REJECTED`, `NONE`) указанного пользователя только по проектам, которыми владеет текущий пользователь. Используется интерфейсом для отображения уже приглашённых людей; проекты других владельцев не возвращаются.

---

## Рекомендации

### GET /api/recommendations/project/{projectId}

Рекомендованные участники для проекта. Учитываются требуемые навыки и статус `lookingForTeam`.

---

## Хакатоны

### GET /api/hackathons

Список хакатонов. Необязательные query-параметры: `format`, `from` (дата в формате ISO, например `2026-05-01`).

### GET /api/hackathons/{id}

Карточка хакатона.

### POST /api/hackathons

Создаёт хакатон. Тело: `title`, `description`, `deadline`, `location`, `format`, `prize`, `link`. Ответ `201 Created`.

### PUT /api/hackathons/{id}

Обновляет хакатон.

### DELETE /api/hackathons/{id}

Удаляет хакатон. Ответ `204 No Content`.

---

## Наставники

### GET /api/mentors

Список наставников.

### GET /api/mentors/{id}

Карточка наставника.

### POST /api/mentors

Создаёт наставника. Тело: `name`, `organization`, `description`, `telegram`, `email`, `skillIds`. Ответ `201 Created`.

### PUT /api/mentors/{id}

Обновляет наставника.

### DELETE /api/mentors/{id}

Удаляет наставника. Ответ `204 No Content`.

---

## Личный чат

### GET /api/chat/conversations

Диалоги текущего пользователя.

### POST /api/chat/conversations/with/{userId}

Открывает или создаёт диалог с пользователем.

### GET /api/chat/conversations/{id}/messages

Сообщения диалога. Доступно только участникам диалога.

### POST /api/chat/conversations/{id}/messages

Отправляет сообщение. Тело: `{ "content": "..." }`. Ответ `201 Created`.

### POST /api/chat/conversations/{id}/read

Отмечает сообщения диалога прочитанными. Ответ `204 No Content`.

### DELETE /api/chat/conversations/{id}

Скрывает диалог только у текущего пользователя. История у собеседника сохраняется. Ответ `204 No Content`.

### GET /api/chat/unread-count

Количество непрочитанных сообщений текущего пользователя.

---

## Общий чат проекта

### GET /api/projects/{projectId}/messages

Последние 100 сообщений общего чата. Доступно владельцу и текущим участникам.

### POST /api/projects/{projectId}/messages

Отправляет сообщение. Ответ `201 Created`.

Тело:

```json
{
  "content": "Текст сообщения",
  "mentionedUserIds": [3, 7]
}
```

`mentionedUserIds` необязателен. Упоминание создаёт уведомление только указанным текущим участникам проекта. Обычное сообщение без упоминаний уведомлений не создаёт. История сохраняется после выхода или исключения автора.

---

## Задачи и комментарии

Маршруты задач доступны владельцу и текущим участникам проекта.

### GET /api/projects/{projectId}/tasks

Доска задач проекта.

### POST /api/projects/{projectId}/tasks

Создаёт задачу. Ответ `201 Created`.

Тело: `title`, `description`, `assigneeId`, `priority`, `dueDate`.

### PUT /api/projects/{projectId}/tasks/{taskId}

Обновляет задачу: название, описание, исполнитель, приоритет, срок.

### PATCH /api/projects/{projectId}/tasks/{taskId}/status

Меняет статус. Тело: `{ "status": "IN_PROGRESS" }`.

### DELETE /api/projects/{projectId}/tasks/{taskId}

Удаляет задачу вместе с комментариями. Доступно автору задачи или владельцу проекта. Ответ `204 No Content`.

### GET /api/projects/{projectId}/tasks/{taskId}/comments

Комментарии задачи в порядке создания.

### POST /api/projects/{projectId}/tasks/{taskId}/comments

Добавляет комментарий. Тело: `{ "content": "..." }`. Ответ `201 Created`.

---

## Уведомления

### GET /api/notifications

Уведомления текущего пользователя.

### GET /api/notifications/unread-count

Количество непрочитанных уведомлений.

### POST /api/notifications/{id}/read

Отмечает уведомление прочитанным. Ответ `204 No Content`.

### POST /api/notifications/read-all

Отмечает все уведомления прочитанными. Ответ `204 No Content`.

### DELETE /api/notifications/{id}

Удаляет одно уведомление текущего пользователя. Чужие уведомления не затрагиваются. Ответ `204 No Content`.

### POST /api/notifications/delete

Удаляет выбранные уведомления текущего пользователя. Тело:

```json
{
  "ids": [12, 15, 18]
}
```

Список `ids` обязателен и не может быть пустым; чужие ID игнорируются. Ответ `204 No Content`.

### DELETE /api/notifications

Удаляет все уведомления текущего пользователя. Ответ `204 No Content`.

---

## Формат ошибок

Ошибки возвращаются в едином виде:

```json
{
  "timestamp": "2026-05-01T12:00:00",
  "status": 403,
  "error": "Forbidden",
  "message": "Текст ошибки",
  "path": "/api/projects/1"
}
```

Основные коды: `400` — некорректный запрос, `401` — неверные credentials, `403` — нет прав, `404` — ресурс не найден, `409` — конфликт (например, email уже занят).

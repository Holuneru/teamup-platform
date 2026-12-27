# База данных TeamUp

## Общая информация

- СУБД: **PostgreSQL**.
- Доступ к данным: **Spring Data JPA / Hibernate**.
- Миграции: **Flyway**, файлы в `src/main/resources/db/migration`.
- Основной профиль использует `spring.jpa.hibernate.ddl-auto: update`, поэтому Hibernate может дополнять схему. Flyway при этом также применяет SQL-миграции при старте.
- Тесты используют профиль `test`: H2 в режиме PostgreSQL, `ddl-auto: create-drop`, Flyway отключён.

Историческая особенность: миграции `V1`–`V7` дополняют схему, созданную Hibernate. `V8` создаёт таблицы резюме полностью. Полная схема «с нуля» только миграциями пока не описывается. При изменении сущностей нужно проверять и JPA-модель, и миграции.

## Сущности и таблицы

| Сущность | Таблица | Назначение |
|---|---|---|
| `User` | `users` | Пользователи платформы |
| `Skill` | `skills` | Навыки |
| `Resume` | `resumes` | Резюме пользователя |
| `ResumeExperience` | `resume_experiences` | Опыт работы в резюме |
| `ResumeProject` | `resume_projects` | Проекты в резюме |
| `ResumeEducation` | `resume_education` | Образование в резюме |
| `Project` | `projects` | Проекты |
| `ProjectVacancy` | `project_vacancies` | Вакансии проекта |
| `ProjectMember` | `project_members` | Членство в проекте |
| `ProjectApplication` | `project_applications` | Заявки на участие |
| `ProjectInvitation` | `project_invitations` | Приглашения в проект |
| `ProjectMessage` | `project_messages` | Общий чат проекта |
| `ProjectTask` | `project_tasks` | Задачи Kanban-доски |
| `TaskComment` | `task_comments` | Комментарии к задачам |
| `Conversation` | `conversations` | Личные диалоги |
| `ChatMessage` | `chat_messages` | Сообщения личных диалогов |
| `UserNotification` | `user_notifications` | Уведомления |
| `Hackathon` | `hackathons` | Каталог хакатонов |
| `Mentor` | `mentors` | Каталог наставников |

Связующие таблицы:

- `user_skills` — `User` ↔ `Skill`;
- `resume_skills` — `Resume` ↔ `Skill`;
- `project_members` — отдельная сущность членства (scalar `projectId`/`userId`);
- `project_required_skills` — `Project` ↔ `Skill` (генерируется Hibernate для `requiredSkills`);
- `vacancy_skills` — `ProjectVacancy` ↔ `Skill`;
- `mentor_skills` — `Mentor` ↔ `Skill`.

---

## users

| Поле | Тип | Ограничения | Описание |
|---|---|---|---|
| `id` | Long | PK, identity | Идентификатор |
| `first_name` | String | NOT NULL | Имя |
| `last_name` | String | NOT NULL | Фамилия |
| `email` | String | NOT NULL, UNIQUE | Логин |
| `password` | String | NOT NULL | BCrypt-хеш |
| `university` | String | | Университет |
| `course` | Integer | | Курс |
| `about` | String(1000) | | Описание профиля |
| `telegram` | String | | Telegram |
| `github` | String | | GitHub |
| `avatar_url` | String | | URL аватара |
| `participation_format` | Enum | | `ONLINE` / `OFFLINE` / `BOTH` |
| `role` | Enum | | `USER` / `MENTOR` / `ADMIN` |
| `created_at` | LocalDateTime | NOT NULL, updatable=false | Дата регистрации |
| `looking_for_team` | Boolean | NOT NULL, default true | Ищет команду |

Связи:

- ManyToMany → `Skill` через `user_skills`;
- OneToMany → `Project` как владелец (`projects.owner_id`);
- ManyToMany → `Project` как участник (`project_members` — отдельная сущность).

---

## skills

| Поле | Тип | Ограничения |
|---|---|---|
| `id` | Long | PK, identity |
| `name` | String | NOT NULL, UNIQUE |

---

## resumes

| Поле | Тип | Ограничения | Описание |
|---|---|---|---|
| `id` | Long | PK, identity | Идентификатор |
| `user_id` | Long | NOT NULL, UNIQUE | Владелец резюме |
| `desired_role` | String(140) | | Желаемая роль |
| `summary` | String(2000) | | Раздел «О себе» |
| `status` | Enum | NOT NULL | `DRAFT` / `PUBLISHED` |
| `participation_format` | Enum | | `ONLINE` / `OFFLINE` / `BOTH` |
| `availability` | String(140) | | Доступность |
| `github_url` | String(300) | | Ссылка на GitHub |
| `portfolio_url` | String(300) | | Портфолио |
| `created_at` | LocalDateTime | NOT NULL, updatable=false | Дата создания |
| `updated_at` | LocalDateTime | NOT NULL | Дата обновления |

Связи:

- ManyToMany → `Skill` через `resume_skills`;
- OneToMany → `ResumeExperience`, `ResumeProject`, `ResumeEducation` с каскадным удалением. При сохранении резюме дочерние списки заменяются целиком.

Одно резюме на пользователя обеспечивается уникальным ограничением `resumes_user_unique (user_id)` и проверкой в сервисе.

---

## resume_skills

| Поле | Тип | Ограничения |
|---|---|---|
| `resume_id` | Long | NOT NULL, часть составного PK |
| `skill_id` | Long | NOT NULL, часть составного PK |

---

## resume_experiences

| Поле | Тип | Ограничения | Описание |
|---|---|---|---|
| `id` | Long | PK, identity | Идентификатор |
| `resume_id` | Long | NOT NULL | Резюме |
| `organization` | String(140) | NOT NULL | Организация |
| `position` | String(140) | NOT NULL | Должность |
| `start_period` | String(7) | NOT NULL | Начало, `ГГГГ-ММ` |
| `end_period` | String(7) | | Окончание, пусто — по настоящее время |
| `description` | String(1000) | | Описание |
| `sort_order` | Integer | NOT NULL | Порядок в разделе |

Индекс: `resume_id`.

---

## resume_projects

| Поле | Тип | Ограничения |
|---|---|---|
| `id` | Long | PK, identity |
| `resume_id` | Long | NOT NULL |
| `title` | String(140) | NOT NULL |
| `link` | String(300) | |
| `role` | String(140) | |
| `description` | String(1000) | |
| `sort_order` | Integer | NOT NULL |

Индекс: `resume_id`.

---

## resume_education

| Поле | Тип | Ограничения |
|---|---|---|
| `id` | Long | PK, identity |
| `resume_id` | Long | NOT NULL |
| `institution` | String(140) | NOT NULL |
| `program` | String(140) | |
| `start_period` | String(7) | `ГГГГ-ММ` |
| `end_period` | String(7) | `ГГГГ-ММ` |
| `description` | String(1000) | |
| `sort_order` | Integer | NOT NULL |

Индекс: `resume_id`.

---

## projects

| Поле | Тип | Ограничения | Описание |
|---|---|---|---|
| `id` | Long | PK, identity | Идентификатор |
| `title` | String | | Название |
| `description` | String(2000) | | Описание |
| `owner_id` | Long | FK → `users.id` | Владелец |
| `created_at` | LocalDateTime | | Дата создания |

Связи:

- ManyToOne → `User` (`owner`);
- ManyToMany → `User` (`members`, историческая модель членства);
- ManyToMany → `Skill` (`requiredSkills`).

> В проекте сосуществуют две модели членства: `Project.members` и `ProjectMember`. Сервисы в основном используют `ProjectMember`; `Project.members` остаётся в сущности и должен учитываться при изменениях.

---

## project_vacancies

| Поле | Тип | Ограничения | Описание |
|---|---|---|---|
| `id` | Long | PK, identity | Идентификатор |
| `project_id` | Long | NOT NULL | Проект |
| `created_by_id` | Long | NOT NULL | Автор (владелец проекта) |
| `title` | String(140) | NOT NULL | Название роли |
| `description` | String(2000) | | Описание |
| `participation_format` | Enum | | `ONLINE` / `OFFLINE` / `BOTH` |
| `status` | Enum | NOT NULL | `OPEN` / `CLOSED` |
| `created_at` | LocalDateTime | NOT NULL, updatable=false | Дата создания |
| `updated_at` | LocalDateTime | NOT NULL | Дата обновления |
| `closed_at` | LocalDateTime | | Дата закрытия (nullable) |

Связи:

- ManyToMany → `Skill` через `vacancy_skills`.

Индексы: `(project_id, status)`, `(status, created_at)`. В каталог попадают только вакансии со статусом `OPEN`; закрытая вакансия доступна владельцу проекта и его участникам. Отдельного удаления вакансий нет: владелец может редактировать, закрывать и открывать их заново. При удалении проекта его вакансии удаляются.

---

## vacancy_skills

| Поле | Тип | Ограничения |
|---|---|---|
| `vacancy_id` | Long | NOT NULL, часть составного PK |
| `skill_id` | Long | NOT NULL, часть составного PK |

---

## project_members

| Поле | Тип | Описание |
|---|---|---|
| `id` | Long | PK, identity |
| `project_id` | Long | Идентификатор проекта |
| `user_id` | Long | Идентификатор пользователя |
| `role` | String | `OWNER` / `MEMBER` |
| `position` | String(100) | Отображаемая роль участника (nullable) |
| `joined_at` | LocalDateTime | Дата вступления |

`role` — системная роль для проверки прав. `position` — должность, которую владелец задаёт вручную; пустое значение хранится как `NULL`.

Уникальное ограничение на пару `project_id` + `user_id` в JPA-модели не объявлено; дубли предотвращаются проверками в сервисах.

---

## project_applications

| Поле | Тип | Описание |
|---|---|---|
| `id` | Long | PK, identity |
| `project_id` | Long | Проект |
| `vacancy_id` | Long | Вакансия, на которую подан отклик (nullable; `NULL` — обычная заявка на проект) |
| `user_id` | Long | Заявитель |
| `status` | Enum | `PENDING` / `ACCEPTED` / `REJECTED` / `REMOVED` |
| `resume_id` | Long | Резюме, приложенное к отклику (nullable) |
| `resume_snapshot` | TEXT | JSON-снимок резюме на момент отклика (nullable) |
| `cover_letter` | String(1000) | Сопроводительное письмо (nullable) |
| `created_at` | LocalDateTime | Дата подачи |
| `updated_at` | LocalDateTime | Дата последнего изменения статуса |

`REMOVED` означает, что заявка закрыта без принятия: участника исключили из проекта или его другая заявка в этот проект была принята. При принятии одной заявки остальные активные (`PENDING`) заявки этого пользователя в том же проекте переводятся в `REMOVED`. Активной считается только заявка в статусе `PENDING`: пока она есть, повторный отклик на ту же вакансию или обычная заявка на тот же проект запрещены. После `REJECTED` или `REMOVED` можно подать новую заявку, прежняя запись сохраняется. Отклики на вакансии и обычная заявка на проект независимы до принятия одной из них.

Снимок резюме хранится в `resume_snapshot` как JSON, поэтому правки резюме не меняют уже отправленные отклики. Если снимок повреждён, API отдаёт `resume: null`, не прерывая загрузку списка.

Индексы: `(user_id, created_at)`, `(project_id, status)`, `(vacancy_id)`.

---

## project_invitations

| Поле | Тип | Описание |
|---|---|---|
| `id` | Long | PK, identity |
| `project_id` | Long | Проект |
| `user_id` | Long | Приглашённый пользователь |
| `status` | Enum | `PENDING` / `ACCEPTED` / `REJECTED` |
| `created_at` | LocalDateTime | Дата приглашения |

При принятии приглашения создаётся `project_members`, если членства ещё нет, и закрывается связанная ожидающая заявка.

---

## project_messages

| Поле | Тип | Описание |
|---|---|---|
| `id` | Long | PK, identity |
| `project_id` | Long | Проект |
| `sender_id` | Long | Автор |
| `content` | String(4000) | Текст |
| `created_at` | LocalDateTime | Время отправки |

Индекс: `(project_id, id)`. История сохраняется после выхода или исключения автора.

---

## project_tasks

| Поле | Тип | Описание |
|---|---|---|
| `id` | Long | PK, identity |
| `project_id` | Long | Проект |
| `created_by_id` | Long | Автор задачи |
| `assignee_id` | Long | Исполнитель, необязательно |
| `title` | String(140) | Название |
| `description` | String(2000) | Описание |
| `status` | Enum | `TODO` / `IN_PROGRESS` / `REVIEW` / `DONE` |
| `priority` | Enum | `LOW` / `MEDIUM` / `HIGH` |
| `due_date` | LocalDate | Срок, необязательно |
| `created_at` | LocalDateTime | Дата создания |

Индекс: `(project_id, status)`. При удалении задачи удаляются её комментарии; при удалении проекта — задачи и комментарии проекта.

---

## task_comments

| Поле | Тип | Описание |
|---|---|---|
| `id` | Long | PK, identity |
| `project_id` | Long | Проект |
| `task_id` | Long | Задача |
| `author_id` | Long | Автор комментария |
| `content` | String(2000) | Текст |
| `created_at` | LocalDateTime | Время создания |

Индексы: `task_id`, `project_id`.

---

## conversations

| Поле | Тип | Описание |
|---|---|---|
| `id` | Long | PK, identity |
| `participant_one_id` | Long | Первый участник |
| `participant_two_id` | Long | Второй участник |
| `last_message_at` | LocalDateTime | Время последнего сообщения |
| `participant_one_deleted_at` | LocalDateTime | Скрытие диалога первым участником |
| `participant_two_deleted_at` | LocalDateTime | Скрытие диалога вторым участником |

Уникальное ограничение: `(participant_one_id, participant_two_id)`.

---

## chat_messages

| Поле | Тип | Описание |
|---|---|---|
| `id` | Long | PK, identity |
| `conversation_id` | Long | Диалог |
| `sender_id` | Long | Отправитель |
| `content` | String(4000) | Текст |
| `created_at` | LocalDateTime | Время отправки |
| `read_at` | LocalDateTime | Время прочтения |

Индекс: `(conversation_id, created_at)`.

---

## user_notifications

| Поле | Тип | Описание |
|---|---|---|
| `id` | Long | PK, identity |
| `recipient_id` | Long | Получатель |
| `actor_id` | Long | Инициатор события, необязательно |
| `type` | Enum | Тип уведомления |
| `title` | String(160) | Заголовок |
| `body` | String(500) | Текст |
| `target_url` | String(300) | Ссылка перехода |
| `created_at` | LocalDateTime | Дата создания |
| `read_at` | LocalDateTime | Дата прочтения |

Индекс: `(recipient_id, created_at)`.

Типы:

- `NEW_MESSAGE`
- `PROJECT_INVITATION`
- `INVITATION_ACCEPTED`
- `INVITATION_REJECTED`
- `APPLICATION_RECEIVED`
- `APPLICATION_ACCEPTED`
- `APPLICATION_REJECTED`
- `PROJECT_MENTION`
- `TASK_ASSIGNED`
- `TASK_COMMENT`
- `TASK_STATUS_CHANGED`

Обычные сообщения в личном и проектном чате уведомлений не создают. Уведомление появляется при упоминании `@` в общем чате проекта и при событиях задач.

---

## hackathons

| Поле | Тип | Описание |
|---|---|---|
| `id` | Long | PK, identity |
| `title` | String | Название |
| `description` | String(4000) | Описание |
| `deadline` | LocalDate | Дедлайн |
| `location` | String | Место |
| `format` | Enum | `ONLINE` / `OFFLINE` / `HYBRID` |
| `prize` | String | Приз |
| `link` | String | Ссылка на регистрацию |

---

## mentors

| Поле | Тип | Описание |
|---|---|---|
| `id` | Long | PK, identity |
| `name` | String | Имя |
| `organization` | String | Организация |
| `description` | String(2000) | Описание |
| `telegram` | String | Telegram |
| `email` | String | Email |

Связи: ManyToMany → `Skill` через `mentor_skills`.

---

## Миграции

| Версия | Файл | Назначение |
|---|---|---|
| V1 | `add_users_created_at.sql` | `users.created_at` |
| V2 | `add_per_user_conversation_visibility.sql` | Скрытие диалога отдельно для каждого участника |
| V3 | `allow_removed_application_status.sql` | Статус заявки `REMOVED` |
| V4 | `create_project_messages.sql` | Таблица сообщений проекта |
| V5 | `create_project_tasks.sql` | Таблица задач проекта |
| V6 | `extend_notification_types.sql` | Расширение типов уведомлений |
| V7 | `add_task_event_notification_types.sql` | Повторно задаёт тот же CHECK-набор типов |
| V8 | `create_resumes.sql` | Таблицы резюме `resumes`, `resume_skills`, `resume_experiences`, `resume_projects`, `resume_education` |
| V9 | `extend_project_applications.sql` | Поля отклика `resume_id`, `resume_snapshot`, `cover_letter`, `updated_at` и индексы |
| V10 | `add_project_member_position.sql` | Отображаемая роль участника `project_members.position` |
| V11 | `create_project_vacancies.sql` | Таблицы `project_vacancies`, `vacancy_skills` и поле `project_applications.vacancy_id` |

`V6` и `V7` содержат одинаковый CHECK-набор; `V7` не добавляет новых значений. Файл `V1` использует PostgreSQL-блок `DO $$` и несовместим с H2, поэтому в тестах Flyway отключён.

При добавлении миграций:

- не изменяйте уже применённые файлы — создавайте новую версию;
- проверяйте совместимость с PostgreSQL;
- тесты выполняются на H2, поэтому PostgreSQL-специфичный SQL в тестах не проверяется автоматически.

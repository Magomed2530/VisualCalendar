-- Основная схема PostgreSQL. Создаёт пользователей, задачи и ограничения их времени, а также таблицы тегов и связей.

-- Создаём таблицу владельцев задач. Уникальность почты нужна для регистрации и поиска аккаунта.
CREATE TABLE IF NOT EXISTS users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email VARCHAR(254) NOT NULL UNIQUE,
    username VARCHAR(100) NOT NULL,
    password_hash TEXT NOT NULL
);

-- Объединяем создание таблиц календаря и ограничений в одну транзакцию.
BEGIN;

-- Расширение позволяет проверять пересечения интервалов отдельно для каждого пользователя.
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- Связываем каждую задачу с аккаунтом. Удаление аккаунта удаляет его задачи.
CREATE TABLE IF NOT EXISTS tasks (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(120) NOT NULL CHECK (btrim(title) <> ''),
    description TEXT,
    start_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    end_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    color VARCHAR(7) NOT NULL DEFAULT '#174a81'
    CHECK (color ~ '^#[0-9A-Fa-f]{6}$'),

    UNIQUE (user_id, id),
    -- Задача может закончиться ровно в полночь после даты начала.
    CONSTRAINT tasks_valid_interval
    CHECK (end_at > start_at AND end_at <= date_trunc('day', start_at) + INTERVAL '1 day'),
    -- Границы диапазона [) позволяют начать следующую задачу в момент окончания предыдущей.
    CONSTRAINT tasks_no_overlap
    EXCLUDE USING gist (user_id WITH =, tsrange(start_at, end_at, '[)') WITH &&)
);

-- Создаём индекс для выборок задач пользователя по времени начала.
CREATE INDEX IF NOT EXISTS tasks_user_start_idx ON tasks (user_id, start_at);

-- Добавляем таблицу меток. Названия уникальны среди меток одного владельца.
CREATE TABLE IF NOT EXISTS tags (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(60) NOT NULL CHECK (btrim(name) <> ''),

    UNIQUE (user_id, name),
    UNIQUE (user_id, id)
);

-- Составные внешние ключи связывают только задачи и теги одного владельца.
CREATE TABLE IF NOT EXISTS task_tags (
    user_id BIGINT NOT NULL,
    task_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,

    PRIMARY KEY (task_id, tag_id),
    FOREIGN KEY (user_id, task_id) REFERENCES tasks(user_id, id) ON DELETE CASCADE,
    FOREIGN KEY (user_id, tag_id) REFERENCES tags(user_id, id) ON DELETE CASCADE
);

-- Фиксируем связанные изменения схемы.
COMMIT;

-- Таблица пользовательских настроек создаётся из db/user_settings.sql при запуске приложения.

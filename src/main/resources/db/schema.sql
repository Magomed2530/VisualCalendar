CREATE TABLE IF NOT EXISTS users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email VARCHAR(254) NOT NULL UNIQUE,
    username VARCHAR(100) NOT NULL,
    password_hash TEXT NOT NULL
);

BEGIN;

CREATE EXTENSION IF NOT EXISTS btree_gist;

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
    CONSTRAINT tasks_valid_interval
    CHECK (end_at > start_at AND end_at <= date_trunc('day', start_at) + INTERVAL '1 day'),
    CONSTRAINT tasks_no_overlap
    EXCLUDE USING gist (user_id WITH =, tsrange(start_at, end_at, '[)') WITH &&)
);

CREATE INDEX IF NOT EXISTS tasks_user_start_idx ON tasks (user_id, start_at);

CREATE TABLE IF NOT EXISTS tags (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(60) NOT NULL CHECK (btrim(name) <> ''),

    UNIQUE (user_id, name),
    UNIQUE (user_id, id)
);

CREATE TABLE IF NOT EXISTS task_tags (
    user_id BIGINT NOT NULL,
    task_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,

    PRIMARY KEY (task_id, tag_id),
    FOREIGN KEY (user_id, task_id) REFERENCES tasks(user_id, id) ON DELETE CASCADE,
    FOREIGN KEY (user_id, tag_id) REFERENCES tags(user_id, id) ON DELETE CASCADE
);

COMMIT;

-- Таблица пользовательских настроек создаётся из db/user_settings.sql при запуске приложения.

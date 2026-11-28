-- Создаёт таблицу user_settings. Для каждого пользователя хранится одна запись с темой и высотой строк.

CREATE TABLE IF NOT EXISTS user_settings (
    -- Первичный ключ по ID пользователя допускает только одну строку настроек на аккаунт.
    user_id BIGINT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    -- Ограничения CHECK разрешают только варианты, заданные в интерфейсе.
    theme VARCHAR(5) NOT NULL DEFAULT 'LIGHT' CHECK (theme IN ('LIGHT', 'DARK')),
    density VARCHAR(8) NOT NULL DEFAULT 'STANDARD' CHECK (density IN ('COMPACT', 'STANDARD', 'ROOMY'))
);

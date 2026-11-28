-- Создаёт таблицу user_settings. Для каждого пользователя хранится одна запись с темой и высотой строк.

CREATE TABLE IF NOT EXISTS user_settings (
    user_id BIGINT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    theme VARCHAR(5) NOT NULL DEFAULT 'LIGHT' CHECK (theme IN ('LIGHT', 'DARK')),
    density VARCHAR(8) NOT NULL DEFAULT 'STANDARD' CHECK (density IN ('COMPACT', 'STANDARD', 'ROOMY'))
);

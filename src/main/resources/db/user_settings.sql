-- Создаёт таблицу user_settings. Для каждого пользователя хранится одна запись с темой, высотой строк и цветом фона.

CREATE TABLE IF NOT EXISTS user_settings (
    -- Первичный ключ по ID пользователя допускает только одну строку настроек на аккаунт.
    user_id BIGINT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    -- Ограничения CHECK разрешают только варианты, заданные в интерфейсе.
    theme VARCHAR(5) NOT NULL DEFAULT 'LIGHT' CHECK (theme IN ('LIGHT', 'DARK')),
    density VARCHAR(8) NOT NULL DEFAULT 'STANDARD' CHECK (density IN ('COMPACT', 'STANDARD', 'ROOMY'))
);

-- Добавляем цвет фона и для аккаунтов, которые сохраняли настройки раньше.
ALTER TABLE user_settings
    ADD COLUMN IF NOT EXISTS background_color VARCHAR(7) NOT NULL DEFAULT '#f3f6fa'
    CHECK (background_color ~ '^#[0-9A-Fa-f]{6}$');

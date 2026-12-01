
CREATE TABLE IF NOT EXISTS user_settings (
    user_id BIGINT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    theme VARCHAR(5) NOT NULL DEFAULT 'LIGHT' CHECK (theme IN ('LIGHT', 'DARK')),
    density VARCHAR(8) NOT NULL DEFAULT 'STANDARD' CHECK (density IN ('COMPACT', 'STANDARD', 'ROOMY'))
);

ALTER TABLE user_settings
    ADD COLUMN IF NOT EXISTS background_color VARCHAR(7) NOT NULL DEFAULT '#f3f6fa'
    CHECK (background_color ~ '^#[0-9A-Fa-f]{6}$');

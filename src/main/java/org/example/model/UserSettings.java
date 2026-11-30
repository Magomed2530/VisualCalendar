// Настройки одного пользователя. Содержит тему, высоту строк, цвет фона и значения по умолчанию для нового аккаунта.

package org.example.model;

public record UserSettings(Theme theme, Density density, String backgroundColor) {

    // Эти значения используются, пока у аккаунта нет сохранённых настроек.
    public static final UserSettings DEFAULTS = new UserSettings(Theme.LIGHT, Density.STANDARD, "#f3f6fa");

    // Имена вариантов темы и высоты совпадают со значениями, которые разрешены в PostgreSQL.
    public enum Theme {
        LIGHT, DARK
    }

    public enum Density {
        COMPACT, STANDARD, ROOMY
    }
}

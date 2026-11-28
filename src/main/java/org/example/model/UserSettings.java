// Настройки одного пользователя. Содержит варианты темы, высоты строк и значения по умолчанию для нового аккаунта.

package org.example.model;

public record UserSettings(Theme theme, Density density) {

    // Эти значения используются, пока у аккаунта нет сохранённых настроек.
    public static final UserSettings DEFAULTS = new UserSettings(Theme.LIGHT, Density.STANDARD);

    // Имена вариантов темы и высоты совпадают со значениями, которые разрешены в PostgreSQL.
    public enum Theme {
        LIGHT, DARK
    }

    public enum Density {
        COMPACT, STANDARD, ROOMY
    }
}

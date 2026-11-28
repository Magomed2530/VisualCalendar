// Настройки одного пользователя. Содержит варианты темы, высоты строк и значения по умолчанию для нового аккаунта.

package org.example.model;

public record UserSettings(Theme theme, Density density) {

    public static final UserSettings DEFAULTS = new UserSettings(Theme.LIGHT, Density.STANDARD);

    public enum Theme {
        LIGHT, DARK
    }

    public enum Density {
        COMPACT, STANDARD, ROOMY
    }
}

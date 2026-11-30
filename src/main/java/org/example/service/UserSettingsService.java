// Проверяет варианты темы, высоты строк и цвета фона. Возвращает значения по умолчанию, пока пользователь не сохранил свой выбор.

package org.example.service;

import org.example.model.UserSettings;
import org.example.model.UserSettings.Density;
import org.example.model.UserSettings.Theme;
import org.example.repository.UserSettingsRepository;

import java.sql.SQLException;

public class UserSettingsService {

    private final UserSettingsRepository repository;

    public UserSettingsService(UserSettingsRepository repository) {
        this.repository = repository;
    }

    public UserSettings get(long userId) throws SQLException {
        // Читаем личные настройки. При отсутствии строки возвращаем стандартный вариант.
        return repository.findByUserId(userId).orElse(UserSettings.DEFAULTS);
    }

    public void save(long userId, String theme, String density, String backgroundColor) throws SQLException {
        // В фон можно передать только HTML-цвет из шести шестнадцатеричных цифр.
        if (backgroundColor == null || !backgroundColor.matches("#[0-9A-Fa-f]{6}")) {
            throw new IllegalArgumentException("Выбери корректный цвет фона.");
        }

        // Проверяем, что присланные строки совпадают с разрешёнными вариантами темы и высоты.
        UserSettings settings;
        try {
            settings = new UserSettings(Theme.valueOf(theme == null ? "" : theme),
                    Density.valueOf(density == null ? "" : density), backgroundColor);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Выбери тему и высоту строк из списка.", exception);
        }

        // Передаём проверенные значения репозиторию для сохранения по ID аккаунта.
        repository.save(userId, settings);
    }
}

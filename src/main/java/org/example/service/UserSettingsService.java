// Проверяет варианты темы и высоты строк. Возвращает значения по умолчанию, пока пользователь не сохранил свой выбор.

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
        return repository.findByUserId(userId).orElse(UserSettings.DEFAULTS);
    }

    public void save(long userId, String theme, String density) throws SQLException {
        UserSettings settings;
        try {
            settings = new UserSettings(Theme.valueOf(theme == null ? "" : theme),
                    Density.valueOf(density == null ? "" : density));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Выбери тему и высоту строк из списка.", exception);
        }

        repository.save(userId, settings);
    }
}

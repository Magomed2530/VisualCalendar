// Описывает чтение и сохранение темы и высоты строк по ID пользователя.

package org.example.repository;

import org.example.model.UserSettings;

import java.sql.SQLException;
import java.util.Optional;

public interface UserSettingsRepository {

    // Отсутствие записи допустимо для аккаунта, который ещё не сохранял настройки.
    Optional<UserSettings> findByUserId(long userId) throws SQLException;

    // Идентификатор аккаунта определяет, чьи настройки будут сохранены.
    void save(long userId, UserSettings settings) throws SQLException;
}

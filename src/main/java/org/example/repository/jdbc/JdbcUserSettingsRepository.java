// Читает и сохраняет настройки в PostgreSQL. Повторное сохранение обновляет существующую запись пользователя.

package org.example.repository.jdbc;

import org.example.model.UserSettings;
import org.example.model.UserSettings.Density;
import org.example.model.UserSettings.Theme;
import org.example.repository.UserSettingsRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class JdbcUserSettingsRepository implements UserSettingsRepository {

    private static final String FIND_SETTINGS = """
            SELECT theme, density, background_color FROM user_settings WHERE user_id = ?
            """;

    // INSERT создаёт настройки при первом сохранении. ON CONFLICT обновляет их при следующих сохранениях.
    private static final String SAVE_SETTINGS = """
            INSERT INTO user_settings (user_id, theme, density, background_color)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (user_id) DO UPDATE
            SET theme = EXCLUDED.theme,
                density = EXCLUDED.density,
                background_color = EXCLUDED.background_color
            """;

    private final DataSource dataSource;

    public JdbcUserSettingsRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<UserSettings> findByUserId(long userId) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_SETTINGS)) {
            statement.setLong(1, userId);
            // Проверяем, есть ли строка настроек для пользователя, и читаем её значения из результата.
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return Optional.of(new UserSettings(
                            Theme.valueOf(rows.getString("theme")),
                            Density.valueOf(rows.getString("density")),
                            rows.getString("background_color")
                    ));
                }
                return Optional.empty();
            }
        }
    }

    @Override
    public void save(long userId, UserSettings settings) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SAVE_SETTINGS)) {
            statement.setLong(1, userId);
            // Сохраняем имена вариантов из enum. В базе для этих столбцов заданы допустимые значения.
            statement.setString(2, settings.theme().name());
            statement.setString(3, settings.density().name());
            statement.setString(4, settings.backgroundColor());
            statement.executeUpdate();
        }
    }
}

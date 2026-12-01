package org.example.listener;

import org.example.repository.jdbc.JdbcUserRepository;
import org.example.repository.jdbc.JdbcTaskRepository;
import org.example.repository.jdbc.JdbcUserSettingsRepository;
import org.example.repository.TaskRepository;
import org.example.service.TaskService;
import org.example.service.UserSettingsService;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.postgresql.ds.PGSimpleDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Properties;


@WebListener
public class ApplicationContextListener implements ServletContextListener {

    public static final String DATA_SOURCE_ATTRIBUTE = "dataSource";
    public static final String USER_REPOSITORY_ATTRIBUTE = "userRepository";
    public static final String TASK_REPOSITORY_ATTRIBUTE = "taskRepository";
    public static final String TASK_SERVICE_ATTRIBUTE = "taskService";
    public static final String SETTINGS_SERVICE_ATTRIBUTE = "settingsService";

    private static final Logger LOGGER =
            LoggerFactory.getLogger(ApplicationContextListener.class);

    @Override
    public void contextInitialized(ServletContextEvent event) {

        PGSimpleDataSource dataSource = new PGSimpleDataSource();

        Properties properties = loadAppProperties();
        dataSource.setURL(requiredProperty(properties, "DB_URL"));
        dataSource.setUser(requiredProperty(properties, "DB_USER"));
        dataSource.setPassword(requiredProperty(properties, "DB_PASSWORD"));
        dataSource.setConnectTimeout(5);

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT id FROM users LIMIT 1")) {
            statement.executeQuery().close();
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Не удалось подключиться к PostgreSQL или прочитать таблицу users",
                    exception);
        }

        event.getServletContext().setAttribute(DATA_SOURCE_ATTRIBUTE, dataSource);
        LOGGER.info("Подключение к PostgreSQL проверено, таблица users доступна");

        event.getServletContext().setAttribute(USER_REPOSITORY_ATTRIBUTE, new JdbcUserRepository(dataSource));
        LOGGER.info("Подключение к PostgreSQL проверено, репозиторий пользователей готов");

        TaskRepository taskRepository = new JdbcTaskRepository(dataSource);
        event.getServletContext().setAttribute(TASK_REPOSITORY_ATTRIBUTE, taskRepository);
        event.getServletContext().setAttribute(TASK_SERVICE_ATTRIBUTE, new TaskService(taskRepository));
        LOGGER.info("Репозиторий и сервис задач готовы");

        try (Connection connection = dataSource.getConnection()) {
            initializeSettingsTable(connection);
        } catch (SQLException | IOException exception) {
            LOGGER.warn("Не удалось подготовить таблицу user_settings. Проверь права базы или выполни db/user_settings.sql", exception);
        }
        event.getServletContext().setAttribute(SETTINGS_SERVICE_ATTRIBUTE,
                new UserSettingsService(new JdbcUserSettingsRepository(dataSource)));
    }

    private static void initializeSettingsTable(Connection connection) throws SQLException, IOException {
        try (PreparedStatement check = connection.prepareStatement(
                "SELECT theme, density, background_color FROM user_settings WHERE FALSE")) {
            check.executeQuery().close();
            return;
        } catch (SQLException exception) {
            String sqlState = exception.getSQLState();
            if (!"42P01".equals(sqlState) && !"42703".equals(sqlState)) {
                throw exception;
            }
        }

        try (InputStream script = ApplicationContextListener.class.getResourceAsStream("/db/user_settings.sql")) {
            if (script == null) {
                throw new IOException("Файл схемы настроек не найден");
            }
            String sql = new String(script.readAllBytes(), StandardCharsets.UTF_8);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.executeUpdate();
            }
        }
    }

    private static Properties loadAppProperties() {
        try (InputStream input = ApplicationContextListener.class.getResourceAsStream("/app.properties")) {
            if (input == null) {
                throw new IllegalStateException(
                        "Файл app.properties не найден в ресурсах приложения");
            }

            Properties properties = new Properties();
            properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
            return properties;
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось прочитать app.properties", exception);
        }
    }

    private static String requiredProperty(Properties properties, String key) {
        String value = properties.getProperty(key);

        if (value == null || value.isEmpty()) {
            throw new IllegalStateException(
                    "В app.properties не заполнено свойство " + key);
        }

        return value;
    }
}
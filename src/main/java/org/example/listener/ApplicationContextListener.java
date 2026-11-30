// При запуске приложения настраивает подключение к PostgreSQL. Подготавливает таблицу настроек и сохраняет сервисы и репозитории в ServletContext.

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

        // PGSimpleDataSource хранит настройки и умеет открывать соединения.
        PGSimpleDataSource dataSource = new PGSimpleDataSource();

        // Загружаем настройки и передаём их драйверу PostgreSQL.
        Properties properties = loadAppProperties();
        dataSource.setURL(requiredProperty(properties, "DB_URL"));
        dataSource.setUser(requiredProperty(properties, "DB_USER"));
        dataSource.setPassword(requiredProperty(properties, "DB_PASSWORD"));
        // setConnectTimeout() - задает драйверу тайм-аут в секундах при установлении сетевого соединения.
        dataSource.setConnectTimeout(5);

        /*
        Три JDBC-объекта, и у каждого своя роль:
        1) Connection - Открытое соединение Java-приложения с PostgreSQL.
        2) PreparedStatement - Подготовленный через это соединение SQL-запрос.
        3) ResultSet - Результат выполнения запроса. Именно его возвращает executeQuery().
         */
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT id FROM users LIMIT 1")) {
            // try c ресурсами сам закроет сначала statement, потом connection
            statement.executeQuery().close();
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Не удалось подключиться к PostgreSQL или прочитать таблицу users",
                    exception);
        }
        // после успешной проверки слушатель сохраняет в ServletContext два объекта:
        // 1) настроенный PGSimpleDataSource
        // 2) JdbcUserRepository, который получил этот dataSource через конструктор

        event.getServletContext().setAttribute(DATA_SOURCE_ATTRIBUTE, dataSource);
        LOGGER.info("Подключение к PostgreSQL проверено, таблица users доступна");

        event.getServletContext().setAttribute(USER_REPOSITORY_ATTRIBUTE, new JdbcUserRepository(dataSource));
        LOGGER.info("Подключение к PostgreSQL проверено, репозиторий пользователей готов");

        // Создаём репозиторий задач и передаём его сервису. Оба доступны через ServletContext.
        TaskRepository taskRepository = new JdbcTaskRepository(dataSource);
        event.getServletContext().setAttribute(TASK_REPOSITORY_ATTRIBUTE, taskRepository);
        event.getServletContext().setAttribute(TASK_SERVICE_ATTRIBUTE, new TaskService(taskRepository));
        LOGGER.info("Репозиторий и сервис задач готовы");

        // При необходимости создаём таблицу настроек или добавляем поле цвета фона.
        try (Connection connection = dataSource.getConnection()) {
            initializeSettingsTable(connection);
        } catch (SQLException | IOException exception) {
            LOGGER.warn("Не удалось подготовить таблицу user_settings. Проверь права базы или выполни db/user_settings.sql", exception);
        }
        // Регистрируем сервис, который будут использовать страница настроек и фильтр оформления.
        event.getServletContext().setAttribute(SETTINGS_SERVICE_ATTRIBUTE,
                new UserSettingsService(new JdbcUserSettingsRepository(dataSource)));
    }

    // Коды 42P01 и 42703 означают отсутствие таблицы и столбца соответственно.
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

        // Читаем SQL из ресурсов приложения и выполняем его в уже открытом соединении.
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
        // Открываем app.properties из ресурсов приложения.
        // getResourceAsStream() начинает путь из папки resources
        try (InputStream input = ApplicationContextListener.class.getResourceAsStream("/app.properties")) {
            if (input == null) {
                throw new IllegalStateException(
                        "Файл app.properties не найден в ресурсах приложения");
            }

            // Properties разбирает строки вида ключ=значение.
            Properties properties = new Properties();
            properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
            return properties;
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось прочитать app.properties", exception);
        }
    }

    private static String requiredProperty(Properties properties, String key) {
        String value = properties.getProperty(key);

        // Если ключ отсутствует или оставлен пустым, указываем его в ошибке.
        if (value == null || value.isEmpty()) {
            throw new IllegalStateException(
                    "В app.properties не заполнено свойство " + key);
        }

        return value;
    }
}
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
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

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
        /*
        PGSimpleDataSource хранит настройки и умеет открывать соединения.
        В этих строках я задаю, куда подключаться и под какой ролью.
        Само соединение откроется чуть позже, при вызове getConnection().
         */
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        // requiredEnv() получает значение переменной окружения.
        // Например, для requiredEnv("DB_URL") будет "jdbc:postgresql://localhost:5432/visualcalendar"
        // setURL сохраняет ее в dataSource
        // Читаем адрес, имя пользователя и пароль базы из окружения процесса Tomcat.
        dataSource.setURL(requiredEnv("DB_URL"));
        dataSource.setUser(requiredEnv("DB_USER"));
        dataSource.setPassword(requiredEnv("DB_PASSWORD"));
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

        // Таблица настроек создаётся только при первом запуске с базой, где её ещё нет.
        try (Connection connection = dataSource.getConnection()) {
            initializeSettingsTable(connection);
        } catch (SQLException | IOException exception) {
            LOGGER.warn("Не удалось подготовить таблицу user_settings. Проверь права базы или выполни db/user_settings.sql", exception);
        }
        // Регистрируем сервис, который будут использовать страница настроек и фильтр оформления.
        event.getServletContext().setAttribute(SETTINGS_SERVICE_ATTRIBUTE,
                new UserSettingsService(new JdbcUserSettingsRepository(dataSource)));
    }

    // Код 42P01 означает отсутствие таблицы. При других ошибках создание таблицы не запускается.
    private static void initializeSettingsTable(Connection connection) throws SQLException, IOException {
        try (PreparedStatement check = connection.prepareStatement(
                "SELECT theme, density FROM user_settings WHERE FALSE")) {
            check.executeQuery().close();
            return;
        } catch (SQLException exception) {
            if (!"42P01".equals(exception.getSQLState())) {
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

    private static String requiredEnv(String name) {
        // getenv() читает переменную из окружения процесса tomcat
        String value = System.getenv(name);

        // Останавливаем настройку подключения, если обязательное значение отсутствует.
        if (value == null || value.isEmpty()) {
            throw new IllegalStateException(
                    "В конфигурации запуска отсутствует переменная " + name);
        }

        return value;
    }
}
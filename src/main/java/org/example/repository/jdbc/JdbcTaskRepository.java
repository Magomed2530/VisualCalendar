// Выполняет SQL для задач через JDBC. Собирает объекты Task из строк результата и учитывает владельца при каждом запросе к задаче.

package org.example.repository.jdbc;

import org.example.model.Task;
import org.example.repository.TaskRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcTaskRepository implements TaskRepository {

    private static final String CREATE_TASK = """
            INSERT INTO tasks (user_id, title, description, start_at, end_at, color)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id, user_id, title, description, start_at, end_at, color
            """;

    // Условия проверяют пересечение задачи с периодом. Задачи, которые только касаются его границы, не попадут в список.
    private static final String FIND_BY_PERIOD = """
            SELECT id, user_id, title, description, start_at, end_at, color
            FROM tasks
            WHERE user_id = ? AND end_at > ? AND start_at < ?
            ORDER BY start_at, id
            """;

    private static final String FIND_BY_ID = """
            SELECT id, user_id, title, description, start_at, end_at, color
            FROM tasks
            WHERE id = ? AND user_id = ?
            """;

    // ID владельца входит в условие обновления. RETURNING отдаёт изменённую запись за один запрос.
    private static final String UPDATE_TASK = """
            UPDATE tasks
            SET title = ?, description = ?, start_at = ?, end_at = ?, color = ?
            WHERE id = ? AND user_id = ?
            RETURNING id, user_id, title, description, start_at, end_at, color
            """;

    // Дата начала удалённой задачи нужна для перехода обратно к её неделе.
    private static final String DELETE_TASK = """
        DELETE FROM tasks
        WHERE id = ? AND user_id = ?
        RETURNING CAST(start_at AS DATE) AS task_day
        """;

    private final DataSource dataSource;

    public JdbcTaskRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Task create(long userId, String title, String description,
                       LocalDateTime startAt, LocalDateTime endAt, String color)
            throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(CREATE_TASK)) {
            statement.setLong(1, userId);
            // Связываем оставшиеся параметры INSERT с полями задачи в порядке, указанном в запросе.
            statement.setString(2, title);
            statement.setString(3, description);
            statement.setObject(4, startAt);
            statement.setObject(5, endAt);
            statement.setString(6, color);

            // Читаем созданную строку, которую возвращает RETURNING, вместе с новым ID.
            return readSingleTask(statement)
                    .orElseThrow(() -> new SQLException("PostgreSQL не вернул созданную задачу"));
        }
    }

    @Override
    public List<Task> findByPeriod(long userId, LocalDateTime startInclusive,
                                   LocalDateTime endExclusive) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_PERIOD)) {
            statement.setLong(1, userId);
            statement.setObject(2, startInclusive);
            statement.setObject(3, endExclusive);

            // Перебираем все строки результата поиска и превращаем каждую в объект Task.
            List<Task> tasks = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    tasks.add(readTask(rows));
                }
            }
            return tasks;
        }
    }

    // Ищем конкретную задачу по паре из её ID и ID владельца.
    @Override
    public Optional<Task> findById(long userId, long taskId) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_ID)) {
            statement.setLong(1, taskId);
            statement.setLong(2, userId);
            return readSingleTask(statement);
        }
    }

    @Override
    public Optional<Task> update(long userId, long taskId, String title, String description,
                                 LocalDateTime startAt, LocalDateTime endAt, String color)
            throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_TASK)) {
            statement.setString(1, title);
            statement.setString(2, description);
            statement.setObject(3, startAt);
            statement.setObject(4, endAt);
            statement.setString(5, color);
            // После новых значений передаём ID задачи и владельца для условия WHERE.
            statement.setLong(6, taskId);
            statement.setLong(7, userId);
            return readSingleTask(statement);
        }
    }

    @Override
    public Optional<LocalDate> delete(long userId, long taskId) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_TASK)) {
            statement.setLong(1, taskId);
            statement.setLong(2, userId);

            try (ResultSet rows = statement.executeQuery()) {
                // Если DELETE вернул строку, берём из неё дату начала. Иначе нужная задача не найдена.
                return rows.next()
                        ? Optional.of(rows.getObject("task_day", LocalDate.class))
                        : Optional.empty();
            }
        }
    }

    private static Optional<Task> readSingleTask(PreparedStatement statement) throws SQLException {
        try (ResultSet rows = statement.executeQuery()) {
            return rows.next() ? Optional.of(readTask(rows)) : Optional.empty();
        }
    }

    // Общий способ собрать Task из именованных столбцов, возвращённых разными запросами.
    private static Task readTask(ResultSet row) throws SQLException {
        return new Task(
                row.getLong("id"),
                row.getLong("user_id"),
                row.getString("title"),
                row.getString("description"),
                row.getObject("start_at", LocalDateTime.class),
                row.getObject("end_at", LocalDateTime.class),
                row.getString("color")
        );
    }
}
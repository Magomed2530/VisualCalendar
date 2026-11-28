package org.example.repository.jdbc;

import org.example.model.Task;
import org.example.repository.TaskRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.Optional;
import java.util.ArrayList;
import java.util.List;

public class JdbcTaskRepository implements TaskRepository {

    private static final String CREATE_TASK = """
            INSERT INTO tasks (user_id, title, description, start_at, end_at, color)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id, user_id, title, description, start_at, end_at, color
            """;

    private static final String FIND_BY_PERIOD = """
            SELECT id, user_id, title, description, start_at, end_at, color
            FROM tasks
            WHERE user_id = ? AND end_at > ? AND start_at < ?
            ORDER BY start_at, id
            """;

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
            statement.setString(2, title);
            statement.setString(3, description);
            statement.setObject(4, startAt);
            statement.setObject(5, endAt);
            statement.setString(6, color);

            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new SQLException("PostgreSQL не вернул созданную задачу");
                }
                return readTask(rows);
            }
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

            List<Task> tasks = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    tasks.add(readTask(rows));
                }
            }
            return tasks;
        }
    }

    @Override
    public Optional<LocalDate> delete(long userId, long taskId) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_TASK)) {
            statement.setLong(1, taskId);
            statement.setLong(2, userId);

            try (ResultSet rows = statement.executeQuery()) {
                return rows.next()
                        ? Optional.of(rows.getObject("task_day", LocalDate.class))
                        : Optional.empty();
            }
        }
    }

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
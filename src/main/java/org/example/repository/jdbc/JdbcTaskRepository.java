// Выполняет SQL для задач через JDBC. Собирает объекты Task из строк результата и учитывает владельца при каждом запросе к задаче.

package org.example.repository.jdbc;

import org.example.model.Task;
import org.example.repository.TaskRepository;

import javax.sql.DataSource;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class JdbcTaskRepository implements TaskRepository {

    private static final String CREATE_TASK = """
            INSERT INTO tasks (user_id, title, description, start_at, end_at, color)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id
            """;

    // Каждый запрос возвращает теги вместе с задачей, даже если её список тегов пуст.
    private static final String SELECT_TASK = """
            SELECT task.id, task.user_id, task.title, task.description, task.start_at, task.end_at, task.color,
                   ARRAY(
                       SELECT tag.name::text
                       FROM task_tags link
                       JOIN tags tag ON tag.user_id = link.user_id AND tag.id = link.tag_id
                       WHERE link.user_id = task.user_id AND link.task_id = task.id
                       ORDER BY tag.name
                   ) AS tag_names
            FROM tasks task
            """;

    // Условия проверяют пересечение задачи с периодом. Задачи, которые только касаются его границы, не попадут в список.
    private static final String FIND_BY_PERIOD = SELECT_TASK + """
            WHERE task.user_id = ? AND task.end_at > ? AND task.start_at < ?
            ORDER BY task.start_at, task.id
            """;

    private static final String FIND_BY_ID = SELECT_TASK + """
            WHERE task.id = ? AND task.user_id = ?
            """;

    // ID владельца входит в условие обновления. Счётчик показывает, изменилась ли строка.
    private static final String UPDATE_TASK = """
            UPDATE tasks
            SET title = ?, description = ?, start_at = ?, end_at = ?, color = ?
            WHERE id = ? AND user_id = ?
            """;

    // Дата начала удалённой задачи нужна для перехода обратно к её неделе.
    private static final String DELETE_TASK = """
        DELETE FROM tasks
        WHERE id = ? AND user_id = ?
        RETURNING CAST(start_at AS DATE) AS task_day
        """;

    private static final String FIND_TAG_NAMES = """
            SELECT name FROM tags WHERE user_id = ? ORDER BY name
            """;

    private static final String CREATE_TAG = """
            INSERT INTO tags (user_id, name) VALUES (?, ?)
            ON CONFLICT (user_id, name) DO NOTHING
            """;

    private static final String UNLINK_TAGS = """
            DELETE FROM task_tags WHERE user_id = ? AND task_id = ?
            """;

    private static final String LINK_TAG = """
            INSERT INTO task_tags (user_id, task_id, tag_id)
            SELECT user_id, ?, id FROM tags WHERE user_id = ? AND name = ?
            """;

    private final DataSource dataSource;

    public JdbcTaskRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Task create(long userId, String title, String description,
                       LocalDateTime startAt, LocalDateTime endAt, String color,
                       List<String> tagNames, String newTag) throws SQLException {
        return inTransaction(connection -> {
            long taskId;
            try (PreparedStatement statement = connection.prepareStatement(CREATE_TASK)) {
                statement.setLong(1, userId);
                // Связываем оставшиеся параметры INSERT с полями задачи в порядке, указанном в запросе.
                statement.setString(2, title);
                statement.setString(3, description);
                statement.setObject(4, startAt);
                statement.setObject(5, endAt);
                statement.setString(6, color);

                // RETURNING отдаёт ID, нужный для привязки тегов.
                try (ResultSet rows = statement.executeQuery()) {
                    if (!rows.next()) {
                        throw new SQLException("PostgreSQL не вернул ID созданной задачи");
                    }
                    taskId = rows.getLong("id");
                }
            }

            return saveTaskTags(connection, userId, taskId, tagNames, newTag);
        });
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
        try (Connection connection = dataSource.getConnection()) {
            return findById(connection, userId, taskId);
        }
    }

    @Override
    public Optional<Task> update(long userId, long taskId, String title, String description,
                                 LocalDateTime startAt, LocalDateTime endAt, String color,
                                 List<String> tagNames, String newTag) throws SQLException {
        return inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(UPDATE_TASK)) {
                statement.setString(1, title);
                statement.setString(2, description);
                statement.setObject(3, startAt);
                statement.setObject(4, endAt);
                statement.setString(5, color);
                // После новых значений передаём ID задачи и владельца для условия WHERE.
                statement.setLong(6, taskId);
                statement.setLong(7, userId);
                if (statement.executeUpdate() == 0) {
                    return Optional.empty();
                }
            }

            return Optional.of(saveTaskTags(connection, userId, taskId, tagNames, newTag));
        });
    }

    @Override
    public List<String> findTagNames(long userId) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_TAG_NAMES)) {
            statement.setLong(1, userId);
            List<String> names = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    names.add(rows.getString("name"));
                }
            }
            return names;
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

    private static Optional<Task> findById(Connection connection, long userId, long taskId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(FIND_BY_ID)) {
            statement.setLong(1, taskId);
            statement.setLong(2, userId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readTask(rows)) : Optional.empty();
            }
        }
    }

    private static Task saveTaskTags(Connection connection, long userId, long taskId,
                                     List<String> tagNames, String newTag) throws SQLException {
        Set<String> names = new LinkedHashSet<>(tagNames);
        if (!newTag.isEmpty()) {
            // Создаём пользовательский тег или используем уже сохранённый с тем же названием.
            try (PreparedStatement statement = connection.prepareStatement(CREATE_TAG)) {
                statement.setLong(1, userId);
                statement.setString(2, newTag);
                statement.executeUpdate();
            }
            names.add(newTag);
        }

        // Пустой выбор снимает связи с задачей. Сами теги остаются доступны в других задачах.
        try (PreparedStatement statement = connection.prepareStatement(UNLINK_TAGS)) {
            statement.setLong(1, userId);
            statement.setLong(2, taskId);
            statement.executeUpdate();
        }

        if (!names.isEmpty()) {
            try (PreparedStatement statement = connection.prepareStatement(LINK_TAG)) {
                statement.setLong(1, taskId);
                statement.setLong(2, userId);
                for (String name : names) {
                    statement.setString(3, name);
                    if (statement.executeUpdate() == 0) {
                        throw new IllegalArgumentException("Один из выбранных тегов недоступен.");
                    }
                }
            }
        }

        return findById(connection, userId, taskId)
                .orElseThrow(() -> new SQLException("Не удалось прочитать сохранённую задачу"));
    }

    private <T> T inTransaction(TaskWrite<T> write) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = write.execute(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException exception) {
                // Откатываем и поля задачи, и связи, если какой-либо шаг не удалось завершить.
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        }
    }

    @FunctionalInterface
    private interface TaskWrite<T> {
        T execute(Connection connection) throws SQLException;
    }

    // Общий способ собрать Task из именованных столбцов, возвращённых разными запросами.
    private static Task readTask(ResultSet row) throws SQLException {
        Array names = row.getArray("tag_names");
        try {
            return new Task(
                    row.getLong("id"),
                    row.getLong("user_id"),
                    row.getString("title"),
                    row.getString("description"),
                    row.getObject("start_at", LocalDateTime.class),
                    row.getObject("end_at", LocalDateTime.class),
                    row.getString("color"),
                    List.of((String[]) names.getArray())
            );
        } finally {
            names.free();
        }
    }
}
// Описывает операции с задачами пользователя. Сервис использует этот интерфейс для поиска, создания, изменения и удаления задач.

package org.example.repository;

import org.example.model.Task;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TaskRepository {

    Task create(long userId, String title, String description,
                LocalDateTime startAt, LocalDateTime endAt, String color)
            throws SQLException;

    List<Task> findByPeriod(long userId, LocalDateTime startInclusive,
                            LocalDateTime endExclusive) throws SQLException;

    Optional<Task> findById(long userId, long taskId) throws SQLException;

    Optional<Task> update(long userId, long taskId, String title, String description,
                          LocalDateTime startAt, LocalDateTime endAt, String color)
            throws SQLException;

    Optional<LocalDate> delete(long userId, long taskId) throws SQLException;
}
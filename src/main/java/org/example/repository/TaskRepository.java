// Описывает операции с задачами пользователя. Сервис использует этот интерфейс для поиска, создания, изменения и удаления задач.

package org.example.repository;

import org.example.model.Task;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TaskRepository {

    // Сохранение возвращает запись с ID, который присвоила база.
    Task create(long userId, String title, String description,
                LocalDateTime startAt, LocalDateTime endAt, String color,
                List<String> tagNames, String newTag) throws SQLException;

    // Поиск по интервалу нужен календарю для загрузки выбранной недели.
    List<Task> findByPeriod(long userId, LocalDateTime startInclusive,
                            LocalDateTime endExclusive) throws SQLException;

    // Пустой Optional означает, что задача с таким ID отсутствует у этого владельца.
    Optional<Task> findById(long userId, long taskId) throws SQLException;

    Optional<Task> update(long userId, long taskId, String title, String description,
                          LocalDateTime startAt, LocalDateTime endAt, String color,
                          List<String> tagNames, String newTag) throws SQLException;

    List<String> findTagNames(long userId) throws SQLException;

    // После удаления возвращаем дату задачи, чтобы снова открыть её неделю.
    Optional<LocalDate> delete(long userId, long taskId) throws SQLException;
}
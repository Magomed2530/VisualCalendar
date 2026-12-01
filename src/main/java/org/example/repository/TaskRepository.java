package org.example.repository;

import org.example.model.Task;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Доступ к задачам и тегам указанного пользователя
 *
 * <p>При сохранении {@code tagNames} содержит выбранные теги, а непустой
 * {@code newTag} добавляет ещё один. При редактировании пустой список и
 * пустая строка снимают с задачи все теги
 */
public interface TaskRepository {

    Task create(long userId, String title, String description,
                LocalDateTime startAt, LocalDateTime endAt, String color,
                List<String> tagNames, String newTag) throws SQLException;

    /**
     * Находит задачи, время которых пересекается с заданным периодом
     *
     * @param userId идентификатор владельца
     * @param startInclusive начало периода, которое в него входит
     * @param endExclusive конец периода, который в него не входит
     * @return задачи владельца в порядке начала, кроме задач, которые только касаются границ периода
     * @throws SQLException если запрос к базе завершился ошибкой
     */
    List<Task> findByPeriod(long userId, LocalDateTime startInclusive,
                            LocalDateTime endExclusive) throws SQLException;

    Optional<Task> findById(long userId, long taskId) throws SQLException;

    Optional<Task> update(long userId, long taskId, String title, String description,
                          LocalDateTime startAt, LocalDateTime endAt, String color,
                          List<String> tagNames, String newTag) throws SQLException;

    List<String> findTagNames(long userId) throws SQLException;

    Optional<LocalDate> delete(long userId, long taskId) throws SQLException;
}
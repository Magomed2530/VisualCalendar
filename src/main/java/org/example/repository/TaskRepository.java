package org.example.repository;

import org.example.model.Task;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public interface TaskRepository {

    Task create(long userId, String title, String description,
                LocalDateTime startAt, LocalDateTime endAt, String color)
            throws SQLException;

    List<Task> findByPeriod(long userId, LocalDateTime startInclusive,
                            LocalDateTime endExclusive) throws SQLException;
}
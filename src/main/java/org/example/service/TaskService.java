package org.example.service;

import org.example.model.Task;
import org.example.repository.TaskRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Optional;

public class TaskService {

    private static final DateTimeFormatter FORM_DATE_TIME =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm")
                    .withResolverStyle(ResolverStyle.STRICT);
    private static final String EXCLUSION_VIOLATION = "23P01";

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    public Task create(long userId, String title, String description,
                       String start, String end, String color)
            throws SQLException, TimeConflictException {
        String cleanTitle = title == null ? "" : title.strip();
        String cleanDescription = description == null ? "" : description.strip();

        if (cleanTitle.isEmpty() || cleanTitle.length() > 120) {
            throw new IllegalArgumentException("Укажи название задачи длиной до 120 символов.");
        }
        if (cleanDescription.length() > 1000) {
            throw new IllegalArgumentException("Описание должно содержать не больше 1000 символов.");
        }
        if (color == null || !color.matches("#[0-9A-Fa-f]{6}")) {
            throw new IllegalArgumentException("Выбери цвет задачи.");
        }

        LocalDateTime startAt = parseTime(start);
        LocalDateTime endAt = parseTime(end);
        if (!endAt.isAfter(startAt)) {
            throw new IllegalArgumentException("Время окончания должно быть позже начала.");
        }
        if (endAt.isAfter(startAt.toLocalDate().plusDays(1).atStartOfDay())) {
            throw new IllegalArgumentException("Задача должна закончиться до конца дня или ровно в полночь.");
        }

        try {
            return taskRepository.create(userId, cleanTitle,
                    cleanDescription.isEmpty() ? null : cleanDescription, startAt, endAt, color);
        } catch (SQLException exception) {
            if (EXCLUSION_VIOLATION.equals(exception.getSQLState())) {
                throw new TimeConflictException(exception);
            }
            throw exception;
        }
    }

    public Optional<LocalDate> delete(long userId, String taskIdParameter) throws SQLException {
        long taskId;
        try {
            taskId = Long.parseLong(taskIdParameter);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Укажи корректный ID задачи.", exception);
        }

        if (taskId <= 0) {
            throw new IllegalArgumentException("Укажи корректный ID задачи.");
        }

        return taskRepository.delete(userId, taskId);
    }

    public List<Task> findByWeek(long userId, LocalDate monday) throws SQLException {
        return taskRepository.findByPeriod(userId, monday.atStartOfDay(), monday.plusWeeks(1).atStartOfDay());
    }

    private static LocalDateTime parseTime(String value) {
        String message = "Укажи корректную дату и время начала и окончания.";
        LocalDateTime time;
        try {
            time = LocalDateTime.parse(value == null ? "" : value, FORM_DATE_TIME);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(message, exception);
        }
        if (time.getYear() < 1 || time.getYear() > 9999) {
            throw new IllegalArgumentException(message);
        }
        return time;
    }

    public static class TimeConflictException extends Exception {
        public TimeConflictException(SQLException cause) {
            super("На это время уже запланирована другая задача.", cause);
        }
    }
}
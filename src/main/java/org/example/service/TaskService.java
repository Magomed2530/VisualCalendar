// Проверяет поля задачи перед записью и вызывает репозиторий. Преобразует ошибку пересечения времени PostgreSQL в сообщение для формы.

package org.example.service;

import org.example.model.Task;
import org.example.repository.TaskRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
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
                       String start, String end, String color, List<String> tagNames, String newTag)
            throws SQLException, TimeConflictException {
        // Проверяем входные строки и получаем значения, готовые к записи в базу.
        TaskFields fields = validateFields(title, description, start, end, color, null);
        String tagToCreate = validateNewTag(newTag);
        try {
            return taskRepository.create(userId, fields.title(), fields.description(),
                    fields.startAt(), fields.endAt(), fields.color(), tagNames, tagToCreate);
        } catch (SQLException exception) {
            throw taskWriteFailure(exception);
        }
    }

    public Optional<Task> findById(long userId, String taskIdParameter) throws SQLException {
        return taskRepository.findById(userId, parseTaskId(taskIdParameter));
    }

    public Optional<Task> update(long userId, Task existingTask, String title, String description,
                                 String start, String end, String color, List<String> tagNames, String newTag)
            throws SQLException, TimeConflictException {
        // При изменении той же задачи используем её сохранённое время для полей, которые пользователь не менял.
        TaskFields fields = validateFields(title, description, start, end, color, existingTask);
        String tagToCreate = validateNewTag(newTag);
        try {
            return taskRepository.update(userId, existingTask.id(), fields.title(), fields.description(),
                    fields.startAt(), fields.endAt(), fields.color(), tagNames, tagToCreate);
        } catch (SQLException exception) {
            throw taskWriteFailure(exception);
        }
    }

    public Optional<LocalDate> delete(long userId, String taskIdParameter) throws SQLException {
        return taskRepository.delete(userId, parseTaskId(taskIdParameter));
    }

    public List<Task> findByWeek(long userId, LocalDate monday) throws SQLException {
        // Период начинается в полночь понедельника и заканчивается в полночь следующего понедельника.
        return taskRepository.findByPeriod(userId, monday.atStartOfDay(), monday.plusWeeks(1).atStartOfDay());
    }

    public List<String> findTagNames(long userId) throws SQLException {
        return taskRepository.findTagNames(userId);
    }

    private static String validateNewTag(String value) {
        // Пробелы по краям убираем так же, как в названии задачи. Пустое поле допустимо.
        String name = value == null ? "" : value.strip();
        if (name.codePointCount(0, name.length()) > 60) {
            throw new IllegalArgumentException("Название тега должно содержать не больше 60 символов.");
        }
        return name;
    }

    private static TaskFields validateFields(String title, String description, String start, String end,
                                            String color, Task existingTask) {
        // Убираем внешние пробелы и отдельно проверяем текст и цвет, полученные из формы.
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

        // Преобразуем строки из полей даты в LocalDateTime, чтобы сравнить начало и окончание.
        LocalDateTime startAt = parseTime(start);
        LocalDateTime endAt = parseTime(end);
        if (existingTask != null) {
            // The form shows minutes. Keep stored seconds when the user leaves a time field as it was.
            startAt = keepOriginalTime(startAt, existingTask.startAt());
            endAt = keepOriginalTime(endAt, existingTask.endAt());
        }
        // Проверяем порядок времени и ограничиваем задачу одним календарным днём с окончанием до полуночи включительно.
        if (!endAt.isAfter(startAt)) {
            throw new IllegalArgumentException("Время окончания должно быть позже начала.");
        }
        if (endAt.isAfter(startAt.toLocalDate().plusDays(1).atStartOfDay())) {
            throw new IllegalArgumentException("Задача должна закончиться до конца дня или ровно в полночь.");
        }

        return new TaskFields(cleanTitle, cleanDescription.isEmpty() ? null : cleanDescription,
                startAt, endAt, color);
    }

    private static LocalDateTime keepOriginalTime(LocalDateTime submitted, LocalDateTime original) {
        return submitted.equals(original.truncatedTo(ChronoUnit.MINUTES)) ? original : submitted;
    }

    private static long parseTaskId(String taskIdParameter) {
        // Преобразуем параметр формы в положительный числовой ID задачи.
        long taskId;
        try {
            taskId = Long.parseLong(taskIdParameter);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Укажи корректный ID задачи.", exception);
        }

        if (taskId <= 0) {
            throw new IllegalArgumentException("Укажи корректный ID задачи.");
        }

        return taskId;
    }

    // Код PostgreSQL 23P01 сообщает о нарушении ограничения, которое запрещает пересечение задач.
    private static TimeConflictException taskWriteFailure(SQLException exception) throws SQLException {
        if (EXCLUSION_VIOLATION.equals(exception.getSQLState())) {
            return new TimeConflictException(exception);
        }
        throw exception;
    }

    private record TaskFields(String title, String description, LocalDateTime startAt,
                              LocalDateTime endAt, String color) {
    }

    private static LocalDateTime parseTime(String value) {
        String message = "Укажи корректную дату и время начала и окончания.";
        // Разбираем дату строго по формату формы, затем проверяем допустимый диапазон года.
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
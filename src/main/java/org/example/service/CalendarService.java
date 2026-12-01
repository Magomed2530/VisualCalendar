// Выбирает семь дней недели и готовит карточки для календаря. Вычисляет положение каждой задачи и группирует карточки по датам.

package org.example.service;

import org.example.model.Task;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CalendarService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final double NANOS_PER_MINUTE = Duration.ofMinutes(1).toNanos();

    public List<LocalDate> getWeekDays(LocalDate date) {
        // Находим начало недели. Если выбранная дата уже понедельник, берём её.
        LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<LocalDate> weekDays = new ArrayList<>(7);

        // Собираем даты от понедельника до воскресенья.
        for (int offset = 0; offset < 7; offset++) {
            weekDays.add(monday.plusDays(offset));
        }
        return weekDays;
    }

    public Map<LocalDate, List<TaskCard>> getTaskCardsByDay(List<Task> tasks) {
        Map<LocalDate, List<TaskCard>> cardsByDay = new HashMap<>();

        for (Task task : tasks) {
            LocalDate day = task.startAt().toLocalDate();
            // Начало считается в минутах от полуночи, длительность берётся из разницы между началом и окончанием.
            double startMinute = task.startAt().toLocalTime().toNanoOfDay() / NANOS_PER_MINUTE;
            double durationMinutes = Duration.between(task.startAt(), task.endAt()).toNanos() / NANOS_PER_MINUTE;

            // Формируем подпись времени. Полночь следующего дня отображается как 24:00 у предыдущего дня.
            String startLabel = task.startAt().format(TIME_FORMAT);
            String endLabel = task.endAt().toLocalDate().equals(day)
                    ? task.endAt().format(TIME_FORMAT)
                    : "24:00";
            // Добавляем к исходным полям задачи данные о времени и размерах карточки.
            TaskCard card = new TaskCard(task.id(), task.title(), task.description(), startLabel + "–" + endLabel,
                    task.color(), startMinute, durationMinutes, task.tagNames());

            // Список для даты создаётся при первой задаче этого дня и затем пополняется.
            cardsByDay.computeIfAbsent(day, ignored -> new ArrayList<>()).add(card);
        }

        return cardsByDay;
    }

    public record TaskCard(
            long id,
            String title,
            String description,
            String timeLabel,
            String color,
            double startMinute,
            double durationMinutes,
            List<String> tagNames
    ) {
    }
}
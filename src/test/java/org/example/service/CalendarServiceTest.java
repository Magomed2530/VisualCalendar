package org.example.service;

import org.example.model.Task;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalendarServiceTest {
    private final CalendarService service = new CalendarService();

    @Test
    void weekStartsOnMondayEvenAcrossMonths() {
        var days = service.getWeekDays(LocalDate.of(2026, 12, 2));

        assertEquals(7, days.size());
        assertEquals(LocalDate.of(2026, 11, 30), days.getFirst());
        assertEquals(LocalDate.of(2026, 12, 6), days.getLast());
        assertEquals(days, service.getWeekDays(days.getFirst()));
    }

    @Test
    void cardsUseTheTaskDateTimeAndTags() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 2, 8, 30, 30);
        Task first = task(1, start, start.plusMinutes(45));
        Task second = task(2, start.plusDays(1), start.plusDays(1).plusHours(1));

        var cards = service.getTaskCardsByDay(List.of(first, second));
        var card = cards.get(start.toLocalDate()).getFirst();

        assertEquals(2, cards.size());
        assertEquals(2, cards.get(second.startAt().toLocalDate()).getFirst().id());
        assertEquals(first.title(), card.title());
        assertEquals(first.description(), card.description());
        assertEquals(first.color(), card.color());
        assertEquals(List.of("Учёба"), card.tagNames());
        assertEquals(510.5, card.startMinute(), 0.001);
        assertEquals(45.0, card.durationMinutes(), 0.001);
        assertEquals("08:30–09:15", card.timeLabel());
    }

    @Test
    void midnightAtEndOfDayIsDisplayedAs24Hours() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 2, 23, 30);

        var cards = service.getTaskCardsByDay(List.of(task(1, start, start.plusMinutes(30))));

        assertEquals("23:30–24:00", cards.get(start.toLocalDate()).getFirst().timeLabel());
    }

    @Test
    void noTasksGiveNoCards() {
        assertTrue(service.getTaskCardsByDay(List.of()).isEmpty());
    }

    private static Task task(long id, LocalDateTime start, LocalDateTime end) {
        return new Task(id, 1, "Практика", "Конспект", start, end, "#174a81", List.of("Учёба"));
    }
}

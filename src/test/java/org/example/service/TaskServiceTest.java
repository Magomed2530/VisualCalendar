package org.example.service;

import org.example.model.Task;
import org.example.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskServiceTest {
    private static final String COLOR = "#174a81";
    private static final String START = "2026-12-02T08:30";
    private static final String END = "2026-12-02T09:30";

    private final RecordingRepository repository = new RecordingRepository();
    private final TaskService service = new TaskService(repository);

    @Test
    void createNormalizesFieldsAndPassesTagsToRepository() throws Exception {
        Task task = service.create(7, "  Практика ", "  ", START, END, COLOR,
                List.of("Учёба"), "  Java  ");

        assertEquals(7, task.userId());
        assertEquals("Практика", task.title());
        assertNull(task.description());
        assertEquals(LocalDateTime.parse(START), task.startAt());
        assertEquals(LocalDateTime.parse(END), task.endAt());
        assertEquals(List.of("Учёба"), task.tagNames());
        assertEquals("Java", repository.newTag);
    }

    @Test
    void taskCanHaveNoTagsAndEndAtMidnight() throws Exception {
        Task task = service.create(7, "Практика", null, START, "2026-12-03T00:00", COLOR,
                List.of(), null);

        assertEquals(LocalDateTime.of(2026, 12, 3, 0, 0), task.endAt());
        assertTrue(task.tagNames().isEmpty());
        assertEquals("", repository.newTag);
    }

    @ParameterizedTest
    @MethodSource("invalidTaskFields")
    void invalidTaskDoesNotReachRepository(String title, String description, String start,
                                           String end, String color, String newTag) {
        assertThrows(IllegalArgumentException.class,
                () -> service.create(7, title, description, start, end, color, List.of(), newTag));
        assertNull(repository.saved);
    }

    private static Stream<Arguments> invalidTaskFields() {
        return Stream.of(
                Arguments.of("  ", null, START, END, COLOR, ""),
                Arguments.of("x".repeat(121), null, START, END, COLOR, ""),
                Arguments.of("Практика", "x".repeat(1001), START, END, COLOR, ""),
                Arguments.of("Практика", null, "2026-02-30T08:30", END, COLOR, ""),
                Arguments.of("Практика", null, START, START, COLOR, ""),
                Arguments.of("Практика", null, START, "2026-12-03T00:01", COLOR, ""),
                Arguments.of("Практика", null, START, END, "#999", ""),
                Arguments.of("Практика", null, START, END, COLOR, "x".repeat(61))
        );
    }

    @Test
    void editingAnUnchangedMinuteKeepsStoredSeconds() throws Exception {
        LocalDateTime start = LocalDateTime.parse(START).plusSeconds(12);
        LocalDateTime end = LocalDateTime.parse(END).plusSeconds(26);
        Task existing = new Task(54, 7, "Старое", null, start, end, COLOR, List.of("Учёба"));

        Task updated = service.update(7, existing, "Новое", null, START, END, COLOR, List.of(), "")
                .orElseThrow();

        assertEquals(54, updated.id());
        assertEquals(7, updated.userId());
        assertEquals(start, updated.startAt());
        assertEquals(end, updated.endAt());
        assertTrue(updated.tagNames().isEmpty());
    }

    @Test
    void overlapIsReportedAsATimeConflict() {
        repository.failure = new SQLException("overlap", "23P01");

        var exception = assertThrows(TaskService.TimeConflictException.class,
                () -> service.create(7, "Практика", null, START, END, COLOR, List.of(), ""));

        assertSame(repository.failure, exception.getCause());
    }

    @Test
    void unrelatedDatabaseErrorKeepsItsCause() {
        repository.failure = new SQLException("connection failed", "08006");

        var exception = assertThrows(SQLException.class,
                () -> service.create(7, "Практика", null, START, END, COLOR, List.of(), ""));

        assertSame(repository.failure, exception);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"abc", "0", "-1", "9223372036854775808"})
    void invalidIdIsRejected(String id) {
        assertThrows(IllegalArgumentException.class, () -> service.findById(7, id));
        assertThrows(IllegalArgumentException.class, () -> service.delete(7, id));
    }

    @Test
    void weekQueryIncludesMondayAndExcludesTheNextMonday() throws Exception {
        LocalDate monday = LocalDate.of(2026, 11, 30);

        service.findByWeek(7, monday);

        assertEquals(7, repository.searchedUser);
        assertEquals(monday.atStartOfDay(), repository.startInclusive);
        assertEquals(monday.plusWeeks(1).atStartOfDay(), repository.endExclusive);
    }

    private static final class RecordingRepository implements TaskRepository {
        private Task saved;
        private String newTag;
        private SQLException failure;
        private long searchedUser;
        private LocalDateTime startInclusive;
        private LocalDateTime endExclusive;

        @Override
        public Task create(long userId, String title, String description, LocalDateTime start, LocalDateTime end,
                           String color, List<String> tagNames, String newTag) throws SQLException {
            return save(1, userId, title, description, start, end, color, tagNames, newTag);
        }

        @Override
        public Optional<Task> update(long userId, long taskId, String title, String description, LocalDateTime start,
                                     LocalDateTime end, String color, List<String> tagNames, String newTag)
                throws SQLException {
            return Optional.of(save(taskId, userId, title, description, start, end, color, tagNames, newTag));
        }

        @Override
        public List<Task> findByPeriod(long userId, LocalDateTime start, LocalDateTime end) {
            searchedUser = userId;
            startInclusive = start;
            endExclusive = end;
            return List.of();
        }

        @Override
        public Optional<Task> findById(long userId, long taskId) {
            throw new AssertionError("Unexpected repository lookup");
        }

        @Override
        public Optional<LocalDate> delete(long userId, long taskId) {
            throw new AssertionError("Unexpected repository delete");
        }

        @Override
        public List<String> findTagNames(long userId) {
            throw new AssertionError("Unexpected tag lookup");
        }

        private Task save(long taskId, long userId, String title, String description, LocalDateTime start,
                          LocalDateTime end, String color, List<String> tagNames, String newTag) throws SQLException {
            if (failure != null) {
                throw failure;
            }
            this.newTag = newTag;
            saved = new Task(taskId, userId, title, description, start, end, color, tagNames);
            return saved;
        }
    }
}

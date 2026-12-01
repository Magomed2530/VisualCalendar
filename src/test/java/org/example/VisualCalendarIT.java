package org.example;

import org.apache.catalina.startup.Tomcat;
import org.example.listener.ApplicationContextListener;
import org.example.model.User;
import org.example.model.UserSettings;
import org.example.model.UserSettings.Density;
import org.example.model.UserSettings.Theme;
import org.example.repository.jdbc.JdbcTaskRepository;
import org.example.repository.jdbc.JdbcUserRepository;
import org.example.repository.jdbc.JdbcUserSettingsRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.AnnotatedElementContext;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.io.TempDirFactory;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VisualCalendarIT {
    private static final String CONTEXT_PATH = "/VisualCalendar";
    private static final String PASSWORD = "correct test passphrase";
    private static final String COLOR = "#174a81";
    private static final LocalDate DATE = LocalDate.of(2026, 12, 2);

    @TempDir(factory = BuildTempDirectory.class)
    static Path temp;

    private static PostgresTestDatabase database;
    private static Tomcat tomcat;
    private static String baseUrl;
    private static JdbcUserRepository users;
    private static JdbcTaskRepository tasks;
    private static JdbcUserSettingsRepository settings;

    @BeforeAll
    static void start() throws Exception {
        database = new PostgresTestDatabase(temp.resolve("postgres"));
        users = new JdbcUserRepository(database.dataSource());
        tasks = new JdbcTaskRepository(database.dataSource());
        settings = new JdbcUserSettingsRepository(database.dataSource());

        // Готовим отдельное веб-приложение с тестовым app.properties
        Path webapp = temp.resolve("webapp");
        copyTree(Path.of("src/main/webapp"), webapp);
        Path compiled = locationOf(ApplicationContextListener.class);
        Path webClasses = webapp.resolve("WEB-INF/classes");
        copyTree(compiled.resolve("org"), webClasses.resolve("org"));
        copyTree(compiled.resolve("db"), webClasses.resolve("db"));
        try (var output = Files.newOutputStream(webClasses.resolve("app.properties"))) {
            database.applicationProperties().store(output, null);
        }

        tomcat = new Tomcat();
        tomcat.setBaseDir(temp.resolve("tomcat").toString());
        tomcat.setPort(0);
        tomcat.getConnector().setProperty("address", "127.0.0.1");
        var context = tomcat.addWebapp(CONTEXT_PATH, webapp.toString());
        context.setParentClassLoader(VisualCalendarIT.class.getClassLoader());
        tomcat.start();

        assertTrue(context.getState().isAvailable(), "Tomcat could not start VisualCalendar");
        baseUrl = "http://127.0.0.1:" + tomcat.getConnector().getLocalPort() + CONTEXT_PATH;
    }

    @AfterAll
    static void stop() throws Exception {
        try {
            if (tomcat != null) {
                try {
                    tomcat.stop();
                } finally {
                    tomcat.destroy();
                }
            }
        } finally {
            if (database != null) {
                database.close();
            }
        }
    }

    @Test
    void jdbcUserLookupBindsEmailAndDuplicateKeepsFirstAccount() throws Exception {
        String email = "o'connor-" + UUID.randomUUID() + "@example.test";
        User created = users.create(email, "Первое имя", "test-hash").orElseThrow();

        assertTrue(users.create(email, "Второе имя", "another-hash").isEmpty());
        assertEquals(created, users.findByEmail(email).orElseThrow());
    }

    @Test
    void jdbcTaskCrudSharesTagsAndKeepsAccountsSeparate() throws Exception {
        long owner = account().id();
        long other = account().id();
        LocalDateTime start = DATE.atTime(8, 0);
        var first = tasks.create(owner, "Первая", null, start, start.plusHours(1), COLOR, List.of(), "Спорт");
        var second = tasks.create(owner, "Вторая", null, start.plusHours(1), start.plusHours(2),
                COLOR, List.of("Спорт"), "Учёба");
        var untagged = tasks.create(owner, "Без тегов", null, start.plusHours(2), start.plusHours(3),
                COLOR, List.of(), "");

        assertEquals(List.of("Спорт"), first.tagNames());
        assertTrue(second.tagNames().containsAll(List.of("Спорт", "Учёба")));
        assertEquals(2, second.tagNames().size());
        assertTrue(untagged.tagNames().isEmpty());
        assertEquals(List.of(first.id(), second.id(), untagged.id()), tasks
                .findByPeriod(owner, DATE.atStartOfDay(), DATE.plusDays(1).atStartOfDay())
                .stream().map(task -> task.id()).toList());
        assertTrue(tasks.findById(other, first.id()).isEmpty());
        assertTrue(tasks.delete(other, first.id()).isEmpty());
        assertTrue(tasks.findTagNames(other).isEmpty());

        var updated = tasks.update(owner, first.id(), "Изменена", null, start, start.plusHours(1), COLOR,
                List.of(), "").orElseThrow();

        assertTrue(updated.tagNames().isEmpty());
        assertEquals(DATE, tasks.delete(owner, first.id()).orElseThrow());
        assertTrue(tasks.findById(owner, first.id()).isEmpty());
        assertTrue(tasks.findById(owner, second.id()).orElseThrow().tagNames().contains("Спорт"));
    }

    @Test
    void jdbcRejectsOverlapsAndRollsBackTaskWhenTagLinkFails() throws Exception {
        long owner = account().id();
        long other = account().id();
        LocalDateTime start = DATE.atTime(8, 0);
        var task = tasks.create(owner, "Исходная", null, start, start.plusHours(1), COLOR, List.of(), "Спорт");
        tasks.create(other, "Чужая", null, start, start.plusHours(1), COLOR, List.of(), "Чужой тег");

        SQLException overlap = assertThrows(SQLException.class,
                () -> tasks.create(owner, "Пересечение", null, start.plusMinutes(5), start.plusHours(1),
                        COLOR, List.of(), ""));

        assertEquals("23P01", overlap.getSQLState());
        assertThrows(IllegalArgumentException.class,
                () -> tasks.update(owner, task.id(), "Не сохранить", null, start, start.plusHours(1),
                        COLOR, List.of("Чужой тег"), "Временный тег"));
        assertEquals(task, tasks.findById(owner, task.id()).orElseThrow());
        assertEquals(List.of("Спорт"), tasks.findTagNames(owner));
    }

    @Test
    void jdbcSettingsUpdateOnlyTheCurrentAccount() throws Exception {
        long owner = account().id();
        long other = account().id();
        settings.save(owner, new UserSettings(Theme.LIGHT, Density.COMPACT, "#4384E8"));
        UserSettings updated = new UserSettings(Theme.DARK, Density.ROOMY, "#ffc044");
        settings.save(owner, updated);

        assertEquals(updated, settings.findByUserId(owner).orElseThrow());
        assertTrue(settings.findByUserId(other).isEmpty());
    }

    @Test
    void siteProtectsCalendarAndHandlesRegisterLoginAndLogout() throws Exception {
        try (HttpClient client = newClient()) {
            assertRedirect(get(client, "/"), 302, "/calendar");
            assertRedirect(get(client, "/calendar"), 302, "/login");

            String email = register(client);
            assertEquals(409, post(client, "/register", Map.of(
                    "email", email, "username", "Другое имя", "password", PASSWORD)).statusCode());
            assertEquals(400, post(client, "/login", Map.of("email", email, "password", "wrong passphrase")).statusCode());
            assertRedirect(post(client, "/login", Map.of("email", email, "password", PASSWORD)), 303, "/calendar");
            assertEquals(200, get(client, "/calendar").statusCode());

            assertRedirect(post(client, "/logout", Map.of()), 303, "/login");
            assertRedirect(get(client, "/calendar"), 302, "/login");
        }
    }

    @Test
    void siteSavesTaskAndSettingsAndLetsUserEditAndDeleteTask() throws Exception {
        try (HttpClient client = newClient()) {
            String email = register(client);
            assertRedirect(post(client, "/login", Map.of("email", email, "password", PASSWORD)), 303, "/calendar");
            assertEquals(200, get(client, "/calendar/tasks/new").statusCode());

            Map<String, String> form = Map.of("title", "Учёба <Java>", "description", "Встреча с O'Connor",
                    "start", DATE + "T08:30", "end", DATE + "T09:30", "color", COLOR, "newTag", "Учёба");
            assertRedirect(post(client, "/calendar/tasks/new", form), 303, "/calendar?week=" + DATE);
            assertEquals(409, post(client, "/calendar/tasks/new", form).statusCode());

            var calendarPage = get(client, "/calendar?week=" + DATE);
            assertEquals(200, calendarPage.statusCode());
            assertTrue(calendarPage.body().contains("Учёба &lt;Java&gt;"));
            assertFalse(calendarPage.body().contains("Учёба <Java>"));
            assertTrue(calendarPage.body().contains("calendar-task-tag-list"));

            var user = users.findByEmail(email).orElseThrow();
            var saved = tasks.findByPeriod(user.id(), DATE.atStartOfDay(), DATE.plusDays(1).atStartOfDay());
            assertEquals(1, saved.size());
            var task = saved.getFirst();

            var editPage = get(client, "/calendar/tasks/edit?taskId=" + task.id());
            assertEquals(200, editPage.statusCode());
            assertTrue(editPage.body().contains("value=\"Учёба\" checked"));

            assertRedirect(post(client, "/calendar/tasks/edit", Map.of("taskId", Long.toString(task.id()),
                    "title", "Практика", "start", DATE + "T08:30", "end", DATE + "T09:30", "color", COLOR)),
                    303, "/calendar?week=" + DATE);
            var edited = tasks.findById(user.id(), task.id()).orElseThrow();
            assertEquals("Практика", edited.title());
            assertTrue(edited.tagNames().isEmpty());

            assertRedirect(post(client, "/calendar/settings", Map.of("week", DATE.toString(),
                    "theme", "DARK", "density", "ROOMY", "backgroundColor", "#ffc044")),
                    303, "/calendar?week=" + DATE);
            var updatedPage = get(client, "/calendar?week=" + DATE);
            assertEquals(200, updatedPage.statusCode());
            assertTrue(updatedPage.body().contains("data-theme=\"DARK\""));
            assertTrue(updatedPage.body().contains("--calendar-background: #ffc044;"));

            assertRedirect(post(client, "/calendar/tasks/delete", Map.of("taskId", Long.toString(task.id()))),
                    303, "/calendar?week=" + DATE);
            assertTrue(tasks.findById(user.id(), task.id()).isEmpty());
        }
    }

    private static User account() throws SQLException {
        return users.create(testEmail(), "Тестовый пользователь", "test-hash").orElseThrow();
    }

    private static String register(HttpClient client) throws Exception {
        String email = testEmail();
        assertRedirect(post(client, "/register", Map.of(
                "email", email, "username", "Тестовый пользователь", "password", PASSWORD)), 303, "/register");
        return email;
    }

    private static String testEmail() {
        return "student-" + UUID.randomUUID() + "@example.test";
    }

    private static HttpClient newClient() {
        return HttpClient.newBuilder()
                .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    private static HttpResponse<String> get(HttpClient client, String path) throws Exception {
        return client.send(request(path).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> post(HttpClient client, String path, Map<String, String> fields)
            throws Exception {
        String body = fields.entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));

        return client.send(request(path)
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private static HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(15));
    }

    private static void assertRedirect(HttpResponse<String> response, int status, String path) {
        assertEquals(status, response.statusCode());
        URI location = URI.create(response.headers().firstValue("Location").orElseThrow());
        String target = location.getRawPath();
        if (location.getRawQuery() != null) {
            target += "?" + location.getRawQuery();
        }
        assertEquals(CONTEXT_PATH + path, target);
    }

    public static final class BuildTempDirectory implements TempDirFactory {
        @Override
        public Path createTempDirectory(AnnotatedElementContext element, ExtensionContext context) throws IOException {
            // Jasper создаёт и переименовывает классы JSP, поэтому используем доступный каталог сборки
            Path build = Files.createDirectories(Path.of("target").toAbsolutePath());
            return Files.createTempDirectory(build, "visualcalendar-it-");
        }
    }

    private static Path locationOf(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI());
    }

    private static void copyTree(Path source, Path destination) throws IOException {
        try (var paths = Files.walk(source)) {
            for (Path path : paths.toList()) {
                Path target = destination.resolve(source.relativize(path));
                if (Files.isDirectory(path)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(path, target);
                }
            }
        }
    }
}

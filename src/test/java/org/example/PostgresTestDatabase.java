package org.example;

import org.postgresql.ds.PGSimpleDataSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.UUID;

final class PostgresTestDatabase implements AutoCloseable {
    private final PGSimpleDataSource base = new PGSimpleDataSource();
    private final PGSimpleDataSource isolated = new PGSimpleDataSource();
    private final String schema = "vc_test_" + UUID.randomUUID().toString().replace("-", "");
    private final LocalTestPostgres postgres;
    private boolean schemaCreated;

    PostgresTestDatabase(Path temporaryDirectory) throws SQLException, IOException {
        String externalUrl = System.getenv("VC_TEST_DB_URL");
        postgres = externalUrl == null || externalUrl.isBlank()
                ? LocalTestPostgres.start(temporaryDirectory)
                : null;

        try {
            String url = postgres == null ? externalUrl : postgres.jdbcUrl();
            String user = postgres == null ? requiredEnv("VC_TEST_DB_USER") : postgres.user();
            String password = postgres == null ? requiredEnv("VC_TEST_DB_PASSWORD") : postgres.password();
            configure(base, url, user, password);
            configure(isolated, url, user, password);
            isolated.setCurrentSchema(schema + ",public");

            try (Connection connection = base.getConnection(); Statement statement = connection.createStatement()) {
                statement.execute("CREATE SCHEMA " + schema);
                schemaCreated = true;
            }

            executeScript("/db/schema.sql");
            executeScript("/db/user_settings.sql");
        } catch (SQLException | IOException | RuntimeException exception) {
            try {
                close();
            } catch (SQLException | IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    PGSimpleDataSource dataSource() {
        return isolated;
    }

    Properties applicationProperties() {
        Properties properties = new Properties();
        properties.setProperty("DB_URL", isolated.getURL());
        properties.setProperty("DB_USER", isolated.getUser());
        properties.setProperty("DB_PASSWORD", isolated.getPassword());
        return properties;
    }

    @Override
    public void close() throws SQLException, IOException {
        // Удаляем только свою схему и закрываем временный экземпляр PostgreSQL, если запустили его сами
        try (LocalTestPostgres ignored = postgres) {
            if (schemaCreated) {
                try (Connection connection = base.getConnection(); Statement statement = connection.createStatement()) {
                    statement.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
                    schemaCreated = false;
                }
            }
        }
    }

    private void executeScript(String resource) throws SQLException, IOException {
        try (var input = PostgresTestDatabase.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IOException("Missing SQL test resource " + resource);
            }
            String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection connection = isolated.getConnection(); Statement statement = connection.createStatement()) {
                statement.execute(sql);
            }
        }
    }

    private static void configure(PGSimpleDataSource source, String url, String user, String password) {
        source.setURL(url);
        source.setUser(user);
        source.setPassword(password);
        source.setConnectTimeout(5);
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Set " + name + " for the separate VisualCalendar test database");
        }
        return value;
    }
}

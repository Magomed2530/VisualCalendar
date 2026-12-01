package org.example;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

final class LocalTestPostgres implements AutoCloseable {
    private static final String USER = "visualcalendar_test";
    private static final String HOST = "127.0.0.1";
    private final Path bin;
    private final Path work;
    private final Path data;
    private final int port;
    private final String password;

    private LocalTestPostgres(Path bin, Path work, int port, String password) {
        this.bin = bin;
        this.work = work;
        this.data = work.resolve("data");
        this.port = port;
        this.password = password;
    }

    static LocalTestPostgres start(Path directory) throws IOException {
        Path work = Files.createDirectories(directory);
        String bin = run(work.resolve("pg-config.log"), "pg_config", "--bindir").strip();
        int port;
        try (ServerSocket socket = new ServerSocket(0, 0, InetAddress.getByName(HOST))) {
            port = socket.getLocalPort();
        }

        String password = UUID.randomUUID().toString();
        LocalTestPostgres postgres = new LocalTestPostgres(Path.of(bin), work, port, password);

        // Пароль существует только в рамках временного тестового PostgreSQL
        Path passwordFile = work.resolve("init-password.txt");
        Files.writeString(passwordFile, password + "\n", StandardCharsets.UTF_8);
        try {
            run(work.resolve("initdb.log"), postgres.tool("initdb"), "-D", postgres.data.toString(),
                    "-U", USER, "--auth=scram-sha-256", "--pwfile=" + passwordFile,
                    "--no-locale", "--encoding=UTF8", "--no-sync");
        } finally {
            Files.deleteIfExists(passwordFile);
        }

        try {
            run(work.resolve("pg-start.log"), postgres.tool("pg_ctl"), "start",
                    "-D", postgres.data.toString(), "-l", work.resolve("postgres.log").toString(),
                    "-o", "-h " + HOST + " -p " + port, "-w", "-t", "20");
        } catch (IOException exception) {
            if (Files.exists(postgres.data.resolve("postmaster.pid"))) {
                try {
                    postgres.close();
                } catch (IOException cleanupException) {
                    exception.addSuppressed(cleanupException);
                }
            }
            throw exception;
        }
        return postgres;
    }

    String jdbcUrl() {
        return "jdbc:postgresql://" + HOST + ":" + port + "/postgres";
    }

    String user() {
        return USER;
    }

    String password() {
        return password;
    }

    @Override
    public void close() throws IOException {
        run(work.resolve("pg-stop.log"), tool("pg_ctl"), "stop",
                "-D", data.toString(), "-m", "fast", "-w", "-t", "20");
    }

    private String tool(String name) {
        return bin.resolve(System.getProperty("os.name").startsWith("Windows") ? name + ".exe" : name)
                .toString();
    }

    private static String run(Path log, String executable, String... arguments) throws IOException {
        List<String> command = new ArrayList<>();
        command.add(executable);
        command.addAll(List.of(arguments));

        Process process;
        try {
            process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .redirectOutput(log.toFile())
                    .start();
        } catch (IOException exception) {
            throw new IOException("Не удалось запустить " + executable
                    + ". Проверь, что инструменты PostgreSQL доступны, или задай VC_TEST_DB_URL для тестовой базы",
                    exception);
        }

        try {
            if (!process.waitFor(45, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IOException("Истекло время выполнения " + executable + ". Журнал " + log);
            }
        } catch (InterruptedException exception) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException("Запуск PostgreSQL прерван", exception);
        }

        String output = new String(Files.readAllBytes(log), StandardCharsets.UTF_8);
        if (process.exitValue() != 0) {
            throw new IOException("Ошибка " + executable + System.lineSeparator() + output);
        }
        return output;
    }
}

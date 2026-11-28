// Работает с таблицей users через JDBC. Добавляет аккаунты и загружает их по почте для входа.

package org.example.repository.jdbc;

import org.example.model.User;
import org.example.repository.UserRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class JdbcUserRepository implements UserRepository {

    private static final String CREATE_USER = """
            INSERT INTO users (email, username, password_hash)
            VALUES (?, ?, ?)
            ON CONFLICT (email) DO NOTHING
            RETURNING id, email, username, password_hash
            """;
    /* (при создании таблицы для email делали условие UNIQUE)
    ON CONFLICT (email) DO NOTHING - если такое адрес уже есть,
    то PostgreSQL пропускает вставку и сохраняет существующую запись.

    RETURNING возвращает ResultSet - это абстрактный указатель на набор строк
    Но если будет CONFLICT (email), то вернет 0 строк
     */

    private static final String FIND_BY_EMAIL = """
            SELECT id, email, username, password_hash
            FROM users
            WHERE email = ?
            """;

    private final DataSource dataSource;

    public JdbcUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<User> create(String email, String username, String passwordHash)
            throws SQLException {
        try (Connection connection = dataSource.getConnection();
             // PreparedStatement нужно для безопасности от SQL-инъекции
             // чтобы передевать параметры в "?", а не склейкой строк
             PreparedStatement statement = connection.prepareStatement(CREATE_USER)) {
            // нумерация в JDBC начинается с единицы
            statement.setString(1, email);
            statement.setString(2, username);
            // В столбец password_hash передаём результат хеширования, подготовленный сервисом.
            statement.setString(3, passwordHash);
            return readUser(statement);
        }
    }

    @Override
    public Optional<User> findByEmail(String email) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             // PreparedStatement - чтобы передавать параметры через "?"
             PreparedStatement statement = connection.prepareStatement(FIND_BY_EMAIL)) {
            statement.setString(1, email);
            return readUser(statement);
        }
    }

    private static Optional<User> readUser(PreparedStatement statement) throws SQLException {
        // Один способ чтения результата используется для поиска по почте и добавления с RETURNING.
        try (ResultSet rows = statement.executeQuery()) {
            // если ResultSet пустой, то next() вернет false
            if (!rows.next()) {
                return Optional.empty();
            }
            // создаем User из данных из ResultSet, но еще оборачиваем в Optional,
            // чтобы вызывающий мог проверить наличие результата (что не null вернет метод)
            return Optional.of(new User(
                    rows.getLong("id"),
                    rows.getString("email"),
                    rows.getString("username"),
                    rows.getString("password_hash")
            ));
        }
    }
}
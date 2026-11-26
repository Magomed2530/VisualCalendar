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
             PreparedStatement statement = connection.prepareStatement(CREATE_USER)) {
            statement.setString(1, email);
            statement.setString(2, username);
            statement.setString(3, passwordHash);
            return readUser(statement);
        }
    }

    @Override
    public Optional<User> findByEmail(String email) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_EMAIL)) {
            statement.setString(1, email);
            return readUser(statement);
        }
    }

    private static Optional<User> readUser(PreparedStatement statement) throws SQLException {
        try (ResultSet rows = statement.executeQuery()) {
            if (!rows.next()) {
                return Optional.empty();
            }

            return Optional.of(new User(
                    rows.getLong("id"),
                    rows.getString("email"),
                    rows.getString("username"),
                    rows.getString("password_hash")
            ));
        }
    }
}
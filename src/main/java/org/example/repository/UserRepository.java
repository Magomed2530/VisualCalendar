// Описывает запись нового пользователя и поиск по электронной почте. Реализацию хранилища получает AuthService.

package org.example.repository;

import org.example.model.User;

import java.sql.SQLException;
import java.util.Optional;

public interface UserRepository {

    Optional<User> create(String email, String username, String passwordHash) throws SQLException;

    Optional<User> findByEmail(String email) throws SQLException;
}
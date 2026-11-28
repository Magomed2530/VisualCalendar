// Описывает запись нового пользователя и поиск по электронной почте. Реализацию хранилища получает AuthService.

package org.example.repository;

import org.example.model.User;

import java.sql.SQLException;
import java.util.Optional;

public interface UserRepository {

    // При повторе почты возвращается пустой результат, который сервис превращает в ошибку регистрации.
    Optional<User> create(String email, String username, String passwordHash) throws SQLException;

    // При входе загружаем пользователя вместе с сохранённым хешем пароля.
    Optional<User> findByEmail(String email) throws SQLException;
}
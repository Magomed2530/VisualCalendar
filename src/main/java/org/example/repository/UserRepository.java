package org.example.repository;

import org.example.model.User;

import java.sql.SQLException;
import java.util.Optional;

public interface UserRepository {

    /**
     * Создаёт аккаунт, если почта ещё свободна
     *
     * @param email адрес электронной почты
     * @param username имя пользователя
     * @param passwordHash вычисленный хеш пароля
     * @return созданный пользователь или пустой результат, если почта занята
     * @throws SQLException если запрос к базе завершился ошибкой
     */
    Optional<User> create(String email, String username, String passwordHash) throws SQLException;

    Optional<User> findByEmail(String email) throws SQLException;
}
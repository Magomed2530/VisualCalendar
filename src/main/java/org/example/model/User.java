// Данные зарегистрированного пользователя. Хранит ID, почту, имя и хеш пароля.

package org.example.model;

public record User(long id, String email, String username, String passwordHash) {

    // Java автоматически создаёт конструктор и методы доступа id(), email(), username() и passwordHash().
}
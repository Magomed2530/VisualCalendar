// Содержит логику регистрации и входа. Проверяет поля, приводит почту к единому виду и работает с хешем пароля через PasswordHasher.

package org.example.service;

import org.example.repository.UserRepository;
import org.example.util.PasswordHasher;
import org.example.model.User;

import java.sql.SQLException;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.Optional;


public class AuthService {

    // [Что-то без пробелов и @] + @ + [Что-то без пробелов и @] + . + [Что-то без пробелов и @]
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    // Запасной хеш позволяет выполнить проверку пароля и для почты, которой нет в базе.
    private static final String DUMMY_HASH = PasswordHasher.hash("no-account-placeholder");
    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    private static String normalizeEmail(String email) {
        // Local.ROOT, чтобы приводить строку к нижнему регистру по строгим международным правилам, а не по правилам той страны, где случайно оказался сервер
        return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
    }

    // При входе ищем аккаунт по нормализованной почте и проверяем переданный пароль по хешу.
    public Optional<User> authenticate(String email, String password) throws SQLException {
        String normalizedEmail = normalizeEmail(email);

        if (normalizedEmail.length() > 254 || !EMAIL_PATTERN.matcher(normalizedEmail).matches()
                || password == null || password.isEmpty()
                || password.codePointCount(0, password.length()) > 128) {
            return Optional.empty();
        }

        Optional<User> user = userRepository.findByEmail(normalizedEmail);
        /* user имеет тип Optional<User>
        map(func) применяет функцию к тому, что внутри optional
         */
        String storedHash = user.map(User::passwordHash).orElse(DUMMY_HASH);
        return PasswordHasher.matches(password, storedHash) ? user : Optional.empty();
    }

    public RegistrationResult register(String email, String username, String password) throws SQLException {
        String normalizedEmail = normalizeEmail(email);
        // Удаляем пробелы по краям имени перед проверкой длины.
        String normalizedUsername = username == null ? "" : username.strip();

        // длина почты не может быть больше 254 (RFC 5321)
        if (normalizedEmail.length() > 254 || !EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            return RegistrationResult.INVALID_EMAIL;
        }
        if (normalizedUsername.isEmpty() || normalizedUsername.length() > 100) {
            return RegistrationResult.INVALID_USERNAME;
        }
        // codePointCount() считает кодовые точки Unicode по всей строке
        // например 😀 считается одной кодовой точкой, хотя String.length() даёт для него два элемента UTF‑16
        int passwordLength = password == null ? 0 : password.codePointCount(0, password.length());
        if (passwordLength < 15 || passwordLength > 128) {
            return RegistrationResult.INVALID_PASSWORD;
        }

        // валидация на формат данных прошла,

        // тогда хешируем пароль
        String passwordHash = PasswordHasher.hash(password);

        // isPresent() вернет true, если внутри коробки Optional есть что-то, если там null, то вернет false
        return userRepository.create(normalizedEmail, normalizedUsername, passwordHash).isPresent()
                ? RegistrationResult.CREATED
                : RegistrationResult.EMAIL_TAKEN;
    }

    // Передаём сервлету результат проверки, чтобы он мог выбрать сообщение для формы.
    public enum RegistrationResult {
        CREATED(""),
        INVALID_EMAIL("Укажи корректный email длиной до 254 символов."),
        INVALID_USERNAME("Имя пользователя должно содержать от 1 до 100 символов."),
        INVALID_PASSWORD("Пароль должен содержать от 15 до 128 символов."),
        EMAIL_TAKEN("Эта почта уже используется.");

        private final String message;

        RegistrationResult(String message) {
            this.message = message;
        }

        public String message() {
            return message;
        }
    }
}
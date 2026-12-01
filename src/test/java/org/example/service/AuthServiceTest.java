package org.example.service;

import org.example.model.User;
import org.example.repository.UserRepository;
import org.example.service.AuthService.RegistrationResult;
import org.example.util.PasswordHasher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest {
    private static final String EMAIL = "student@example.test";
    private static final String PASSWORD = "correct test passphrase";

    private final InMemoryUsers repository = new InMemoryUsers();
    private final AuthService service = new AuthService(repository);

    @Test
    void registerNormalizesEmailAndStoresPasswordHash() throws Exception {
        assertEquals(RegistrationResult.CREATED, service.register("  STUDENT@example.test ", "  Студент ", PASSWORD));

        User saved = repository.users.get(EMAIL);
        assertEquals("Студент", saved.username());
        assertNotEquals(PASSWORD, saved.passwordHash());
        assertTrue(PasswordHasher.matches(PASSWORD, saved.passwordHash()));
    }

    @Test
    void registrationWithTheSameNormalizedEmailKeepsOriginalUser() throws Exception {
        assertEquals(RegistrationResult.CREATED, service.register(EMAIL, "Студент", PASSWORD));
        assertEquals(RegistrationResult.EMAIL_TAKEN, service.register("STUDENT@example.test", "Другое имя", PASSWORD));

        assertEquals(1, repository.users.size());
        assertEquals("Студент", repository.users.get(EMAIL).username());
    }

    @ParameterizedTest
    @MethodSource("invalidRegistrationFields")
    void invalidRegistrationDoesNotWriteToRepository(String email, String name, String password,
                                                     RegistrationResult expected) throws Exception {
        assertEquals(expected, service.register(email, name, password));
        assertTrue(repository.users.isEmpty());
    }

    private static Stream<Arguments> invalidRegistrationFields() {
        return Stream.of(
                Arguments.of("bad-email", "Студент", PASSWORD, RegistrationResult.INVALID_EMAIL),
                Arguments.of(EMAIL, "  ", PASSWORD, RegistrationResult.INVALID_USERNAME),
                Arguments.of(EMAIL, "Студент", "x".repeat(14), RegistrationResult.INVALID_PASSWORD),
                Arguments.of(EMAIL, "Студент", "x".repeat(129), RegistrationResult.INVALID_PASSWORD)
        );
    }

    @Test
    void authenticateChecksPasswordAndNormalizesEmail() throws Exception {
        service.register(EMAIL, "Студент", PASSWORD);
        User saved = repository.users.get(EMAIL);

        assertEquals(Optional.of(saved), service.authenticate("  STUDENT@example.test ", PASSWORD));
        assertTrue(service.authenticate(EMAIL, "wrong passphrase").isEmpty());
        assertTrue(service.authenticate("missing@example.test", PASSWORD).isEmpty());
        assertTrue(service.authenticate(EMAIL, null).isEmpty());
    }

    private static final class InMemoryUsers implements UserRepository {
        private final Map<String, User> users = new HashMap<>();

        @Override
        public Optional<User> create(String email, String username, String passwordHash) {
            User user = new User(users.size() + 1L, email, username, passwordHash);
            return users.putIfAbsent(email, user) == null ? Optional.of(user) : Optional.empty();
        }

        @Override
        public Optional<User> findByEmail(String email) {
            return Optional.ofNullable(users.get(email));
        }
    }
}

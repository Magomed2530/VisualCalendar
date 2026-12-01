package org.example.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {
    private static final String PASSWORD = "Проверочный пароль с буквами";

    @Test
    void correctPasswordMatchesItsHash() {
        String hash = PasswordHasher.hash(PASSWORD);

        assertTrue(PasswordHasher.matches(PASSWORD, hash));
        assertFalse(PasswordHasher.matches(PASSWORD + "1", hash));
    }

    @Test
    void samePasswordGetsDifferentSaltedHashes() {
        assertNotEquals(PasswordHasher.hash(PASSWORD), PasswordHasher.hash(PASSWORD));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"broken-hash", "pbkdf2-sha256$600000$?$ABCD"})
    void invalidHashCannotMatch(String storedHash) {
        assertFalse(PasswordHasher.matches(PASSWORD, storedHash));
    }
}

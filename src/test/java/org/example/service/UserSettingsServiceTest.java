package org.example.service;

import org.example.model.UserSettings;
import org.example.model.UserSettings.Density;
import org.example.model.UserSettings.Theme;
import org.example.repository.UserSettingsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserSettingsServiceTest {
    private final InMemorySettings repository = new InMemorySettings();
    private final UserSettingsService service = new UserSettingsService(repository);

    @Test
    void accountWithoutSavedSettingsUsesDefaults() throws Exception {
        assertEquals(UserSettings.DEFAULTS, service.get(7));
    }

    @Test
    void settingsBelongToTheirAccountAndGridModeIsIndependentOfBackground() throws Exception {
        service.save(7, "LIGHT", "COMPACT", "#4384E8");
        service.save(7, "DARK", "COMPACT", "#4384E8");

        assertEquals(new UserSettings(Theme.DARK, Density.COMPACT, "#4384E8"), service.get(7));
        assertEquals(UserSettings.DEFAULTS, service.get(8));
    }

    @ParameterizedTest
    @CsvSource({"AUTO, STANDARD, #4384E8", "LIGHT, WIDE, #4384E8", "LIGHT, STANDARD, #123"})
    void invalidSettingsAreRejected(String theme, String density, String color) {
        assertThrows(IllegalArgumentException.class, () -> service.save(7, theme, density, color));
        assertTrue(repository.settings.isEmpty());
    }

    private static final class InMemorySettings implements UserSettingsRepository {
        private final Map<Long, UserSettings> settings = new HashMap<>();

        @Override
        public Optional<UserSettings> findByUserId(long userId) {
            return Optional.ofNullable(settings.get(userId));
        }

        @Override
        public void save(long userId, UserSettings value) {
            settings.put(userId, value);
        }
    }
}

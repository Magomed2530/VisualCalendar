package org.example.model;

public record UserSettings(Theme theme, Density density, String backgroundColor) {

    public static final UserSettings DEFAULTS = new UserSettings(Theme.LIGHT, Density.STANDARD, "#f3f6fa");

    public enum Theme {
        LIGHT, DARK
    }

    public enum Density {
        COMPACT, STANDARD, ROOMY
    }
}

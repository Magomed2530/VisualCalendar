package org.example.model;

import java.time.LocalDateTime;

public record Task(
        long id,
        long userId,
        String title,
        String description,
        LocalDateTime startAt,
        LocalDateTime endAt,
        String color
) {
}
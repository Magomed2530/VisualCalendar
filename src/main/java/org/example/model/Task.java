package org.example.model;

import java.time.LocalDateTime;
import java.util.List;

public record Task(
        long id,
        long userId,
        String title,
        String description,
        LocalDateTime startAt,
        LocalDateTime endAt,
        String color,
        List<String> tagNames
) {
    public Task {
        tagNames = List.copyOf(tagNames);
    }
}
// Данные одной задачи из таблицы tasks. Хранит владельца, название, описание, время начала и окончания, цвет карточки и теги.

package org.example.model;

import java.time.LocalDateTime;
import java.util.List;

public record Task(
        long id,
        // ID владельца связывает задачу с зарегистрированным пользователем.
        long userId,
        String title,
        String description,
        // Начало и окончание хранят местные дату и время без часового пояса.
        LocalDateTime startAt,
        LocalDateTime endAt,
        String color,
        List<String> tagNames
) {
    public Task {
        tagNames = List.copyOf(tagNames);
    }
}
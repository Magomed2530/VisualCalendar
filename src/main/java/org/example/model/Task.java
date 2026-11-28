// Данные одной задачи из таблицы tasks. Хранит владельца, название, описание, время начала и окончания, а также цвет карточки.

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
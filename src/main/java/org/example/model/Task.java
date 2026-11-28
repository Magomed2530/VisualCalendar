// Данные одной задачи из таблицы tasks. Хранит владельца, название, описание, время начала и окончания, а также цвет карточки.

package org.example.model;

import java.time.LocalDateTime;

public record Task(
        long id,
        // ID владельца связывает задачу с зарегистрированным пользователем.
        long userId,
        String title,
        String description,
        // Начало и окончание хранят местные дату и время без часового пояса.
        LocalDateTime startAt,
        LocalDateTime endAt,
        String color
) {
}
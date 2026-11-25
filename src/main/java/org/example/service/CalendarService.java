package org.example.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

public class CalendarService {

    public List<LocalDate> getWeekDays(LocalDate date) {
        LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<LocalDate> weekDays = new ArrayList<>(7);

        for (int offset = 0; offset < 7; offset++) {
            weekDays.add(monday.plusDays(offset));
        }

        return weekDays;
    }
}
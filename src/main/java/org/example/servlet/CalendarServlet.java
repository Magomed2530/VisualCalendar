package org.example.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.service.CalendarService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;

@WebServlet("/calendar")
public class CalendarServlet extends HttpServlet {

    private static final Logger LOGGER = LoggerFactory.getLogger(CalendarServlet.class);

    private final CalendarService calendarService = new CalendarService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String weekParameter = request.getParameter("week");

        try {
            LocalDate selectedDate = weekParameter == null
                    ? LocalDate.now()
                    : LocalDate.parse(weekParameter);

            List<LocalDate> weekDays = calendarService.getWeekDays(selectedDate);
            LocalDate monday = weekDays.getFirst();

            request.setAttribute("weekDays", weekDays);
            request.setAttribute("previousWeek", monday.minusWeeks(1));
            request.setAttribute("nextWeek", monday.plusWeeks(1));

            LOGGER.debug("Выбрана неделя с понедельника {}", monday);
        } catch (DateTimeException exception) {
            LOGGER.warn("Запрос календаря отклонён из-за недопустимой даты в параметре week");
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Укажи допустимую дату в параметре week в формате ГГГГ-ММ-ДД.");
            return;
        }

        request.setAttribute("pageTitle", "Календарь");
        request.getRequestDispatcher("/WEB-INF/jsp/calendar.jsp").forward(request, response);
    }
}
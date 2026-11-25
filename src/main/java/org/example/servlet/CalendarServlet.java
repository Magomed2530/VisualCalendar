package org.example.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.service.CalendarService;

import java.io.IOException;
import java.time.LocalDate;

@WebServlet("/calendar")
public class CalendarServlet extends HttpServlet {

    private final CalendarService calendarService = new CalendarService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("pageTitle", "Календарь");
        request.setAttribute("weekDays", calendarService.getWeekDays(LocalDate.now()));
        request.getRequestDispatcher("/WEB-INF/jsp/calendar.jsp").forward(request, response);
    }
}
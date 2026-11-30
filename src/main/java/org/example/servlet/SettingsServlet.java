// Открывает и сохраняет настройки аккаунта. После сохранения возвращает пользователя к той неделе, с которой он пришёл.

package org.example.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.listener.ApplicationContextListener;
import org.example.service.UserSettingsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@WebServlet("/calendar/settings")
public class SettingsServlet extends HttpServlet {

    private static final Logger LOGGER = LoggerFactory.getLogger(SettingsServlet.class);
    private static final String SETTINGS_JSP = "/WEB-INF/jsp/settings.jsp";

    private UserSettingsService settingsService;

    @Override
    public void init() throws ServletException {
        Object attribute = getServletContext().getAttribute(ApplicationContextListener.SETTINGS_SERVICE_ATTRIBUTE);
        if (!(attribute instanceof UserSettingsService service)) {
            throw new ServletException("Сервис настроек не настроен");
        }
        settingsService = service;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Перед открытием формы определяем, на какую неделю нужно будет вернуться.
        showForm(request, response, selectedWeek(request.getParameter("week")));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Связываем настройки с аккаунтом из сессии и считываем неделю из формы.
        long userId = (Long) request.getAttribute(LoginServlet.USER_ID_ATTRIBUTE);
        LocalDate week = selectedWeek(request.getParameter("week"));

        try {
            // Проверяем выбранные варианты в сервисе и сохраняем настройки пользователя.
            settingsService.save(userId, request.getParameter("theme"),
                    request.getParameter("density"), request.getParameter("backgroundColor"));
        } catch (IllegalArgumentException exception) {
            // Если получен неизвестный вариант, показываем сообщение на этой же странице.
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("error", exception.getMessage());
            showForm(request, response, week);
            return;
        } catch (SQLException exception) {
            LOGGER.error("Не удалось сохранить настройки пользователя", exception);
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            request.setAttribute("error", "Настройки пока не удалось сохранить. Попробуй ещё раз.");
            showForm(request, response, week);
            return;
        }

        LOGGER.info("Настройки пользователя {} сохранены", userId);
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        // Переход использует неделю, которую пользователь просматривал перед открытием настроек.
        response.setHeader("Location", request.getContextPath() + "/calendar?week=" + week);
    }

    private static LocalDate selectedWeek(String parameter) {
        if (parameter != null) {
            try {
                LocalDate date = LocalDate.parse(parameter);
                if (date.getYear() >= 1 && date.getYear() <= 9999) {
                    return date;
                }
            } catch (DateTimeParseException ignored) {
                // При неверной дате покажем текущую неделю.
            }
        }
        return LocalDate.now();
    }

    private static void showForm(HttpServletRequest request, HttpServletResponse response, LocalDate week)
            throws ServletException, IOException {
        // Шаблон использует дату недели и в форме, и в ссылке возврата в календарь.
        request.setAttribute("calendarWeek", week);
        request.getRequestDispatcher(SETTINGS_JSP).forward(request, response);
    }
}

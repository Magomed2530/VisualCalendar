// Обрабатывает GET /calendar. Загружает задачи владельца на выбранную неделю и передаёт даты, список задач и карточки в calendar.jsp.

package org.example.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.service.CalendarService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.example.listener.ApplicationContextListener;
import org.example.service.TaskService;
import org.example.model.Task;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.sql.SQLException;

@WebServlet("/calendar")
public class CalendarServlet extends HttpServlet {

    private static final Logger LOGGER = LoggerFactory.getLogger(CalendarServlet.class);

    private final CalendarService calendarService = new CalendarService();

    private TaskService taskService;

    @Override
    public void init() throws ServletException {
        Object attribute = getServletContext().getAttribute(ApplicationContextListener.TASK_SERVICE_ATTRIBUTE);
        if (!(attribute instanceof TaskService service)) {
            throw new ServletException("Сервис задач не настроен");
        }
        taskService = service;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Читаем дату из ссылки навигации. Без неё показываем текущую неделю.
        String weekParameter = request.getParameter("week");

        try {
            LocalDate selectedDate = weekParameter == null
                    ? LocalDate.now()
                    : LocalDate.parse(weekParameter);

            if (selectedDate.getYear() < 1 || selectedDate.getYear() > 9999) {
                throw new DateTimeException("Дата вне диапазона");
            }

            // Находим понедельник и готовим даты для всех семи колонок календаря.
            List<LocalDate> weekDays = calendarService.getWeekDays(selectedDate);
            LocalDate monday = weekDays.getFirst();

            // Берём ID из проверенной сессии и загружаем задачи этого пользователя за неделю.
            long userId = (Long) request.getAttribute(LoginServlet.USER_ID_ATTRIBUTE);
            List<Task> tasks = taskService.findByWeek(userId, monday);
            // JSP получает задачи для списка и карточки, сгруппированные по дням, для сетки.
            request.setAttribute("tasks", tasks);
            request.setAttribute("taskCardsByDay", calendarService.getTaskCardsByDay(tasks));

            request.setAttribute("weekDays", weekDays);
            // Готовим даты для перехода назад и вперёд на одну неделю.
            request.setAttribute("previousWeek", monday.minusWeeks(1));
            request.setAttribute("nextWeek", monday.plusWeeks(1));

            LOGGER.debug("Выбрана неделя с понедельника {}", monday);
        } catch (DateTimeException exception) {
            LOGGER.warn("Запрос календаря отклонён из-за недопустимой даты в параметре week");
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Укажи допустимую дату в параметре week в формате ГГГГ-ММ-ДД.");
            return;
        } catch (SQLException exception) {
            LOGGER.error("Не удалось загрузить задачи недели", exception);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Календарь временно недоступен.");
            return;
        }

        // Передаём запрос шаблону после того, как все данные календаря собраны.
        request.setAttribute("pageTitle", "Календарь");
        request.getRequestDispatcher("/WEB-INF/jsp/calendar.jsp").forward(request, response);
    }
}
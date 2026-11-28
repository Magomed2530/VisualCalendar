// Обрабатывает POST для удаления задачи владельца. Использует дату удалённой задачи для возврата к нужной неделе.

package org.example.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.listener.ApplicationContextListener;
import org.example.service.TaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;

@WebServlet("/calendar/tasks/delete")
public class DeleteTaskServlet extends HttpServlet {

    private static final Logger LOGGER = LoggerFactory.getLogger(DeleteTaskServlet.class);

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
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        // Из запроса берём ID вошедшего пользователя, а из формы читаем ID задачи.
        long userId = (Long) request.getAttribute(LoginServlet.USER_ID_ATTRIBUTE);
        String taskId = request.getParameter("taskId");
        Optional<LocalDate> taskDay;

        try {
            // Удаление в базе выполняется с проверкой владельца.
            taskDay = taskService.delete(userId, taskId);
        } catch (IllegalArgumentException exception) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, exception.getMessage());
            return;
        } catch (SQLException exception) {
            LOGGER.error("Не удалось удалить задачу", exception);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Удаление задачи временно недоступно.");
            return;
        }

        // Для отсутствующей или чужой задачи показываем одинаковый ответ 404.
        if (taskDay.isEmpty()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Задача не найдена.");
            return;
        }

        LOGGER.info("Удалена задача с ID {}", taskId);
        // После удаления открываем календарь GET-запросом для даты удалённой задачи.
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location", request.getContextPath() + "/calendar?week=" + taskDay.get());
    }
}

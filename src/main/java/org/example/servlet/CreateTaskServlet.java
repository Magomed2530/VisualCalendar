// Обрабатывает создание задачи. GET открывает форму, POST передаёт поля сервису и при успехе открывает неделю новой задачи.

package org.example.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.listener.ApplicationContextListener;
import org.example.model.Task;
import org.example.service.TaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;

@WebServlet("/calendar/tasks/new")
public class CreateTaskServlet extends HttpServlet {

    private static final Logger LOGGER = LoggerFactory.getLogger(CreateTaskServlet.class);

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
        // Для новой задачи подставляем начальный цвет и открываем общую JSP-форму.
        request.setAttribute("color", "#174a81");
        long userId = (Long) request.getAttribute(LoginServlet.USER_ID_ATTRIBUTE);
        TaskForm.show(taskService, request, response, userId, List.of(), null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Указываем UTF-8 перед чтением русскоязычных полей формы.
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        long userId = (Long) request.getAttribute(LoginServlet.USER_ID_ATTRIBUTE);

        // Собираем поля задачи из POST-запроса. ID владельца берётся из атрибута, который поставил фильтр.
        String title = request.getParameter("title");
        String description = request.getParameter("description");
        String start = request.getParameter("start");
        String end = request.getParameter("end");
        String color = request.getParameter("color");
        List<String> tagNames = TaskForm.selectedTagNames(request);
        String newTag = request.getParameter("newTag");

        try {
            // Передаём значения сервису. Он проверяет интервал и сохраняет задачу через репозиторий.
            Task task = taskService.create(userId, title, description, start, end, color, tagNames, newTag);
            LOGGER.info("Создана задача с ID {}", task.id());
            // Ответ 303 переводит браузер с отправки формы на GET календаря. Обновление страницы повторит GET.
            response.setStatus(HttpServletResponse.SC_SEE_OTHER);
            response.setHeader("Location", request.getContextPath()
                    + "/calendar?week=" + task.startAt().toLocalDate());
            return;
        } catch (IllegalArgumentException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("error", exception.getMessage());
        } catch (TaskService.TimeConflictException exception) {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            request.setAttribute("error", exception.getMessage());
        } catch (SQLException exception) {
            LOGGER.error("Не удалось сохранить задачу", exception);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Сохранение задачи временно недоступно.");
            return;
        }

        // После ошибки возвращаем в форму введённый текст, время и цвет.
        request.setAttribute("title", title);
        request.setAttribute("description", description);
        request.setAttribute("start", start);
        request.setAttribute("end", end);
        request.setAttribute("color", color);
        TaskForm.show(taskService, request, response, userId, tagNames, newTag);
    }
}